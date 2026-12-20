package com.ousl.sheild_mutual_insurance.claimmanager.event;

import com.ousl.sheild_mutual_insurance.claimmanager.dto.ApiDtos.*;
import com.ousl.sheild_mutual_insurance.claimmanager.service.ClaimService;
import jakarta.validation.Validator;
import org.springframework.context.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.scheduling.annotation.Scheduled;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.regions.Region;
import java.time.Duration;
import tools.jackson.databind.json.JsonMapper;

@Component
@Profile("aws")
public class AwsQueueAdapter implements NotificationPublisher {
    private final SqsClient sqs;
    private final JsonMapper json;
    private final ClaimService service;
    private final Validator validator;
    private final String resultQueue, notificationQueue;

    public AwsQueueAdapter(SqsClient sqs, JsonMapper json, ClaimService service, Validator validator,
            @Value("${app.sqs.result-url}") String resultQueue,
            @Value("${app.sqs.notification-url}") String notificationQueue) {
        this.sqs = sqs;
        this.json = json;
        this.service = service;
        this.validator = validator;
        this.resultQueue = resultQueue;
        this.notificationQueue = notificationQueue;
    }

    @Override
    public void publish(Notification event) {
        var payload = new ClaimStatusNotificationPayload(
                event.claimId(),
                event.status(),
                event.email());
        String body = json.writeValueAsString(payload);
        sqs.sendMessage(b -> {
            b.queueUrl(notificationQueue).messageBody(body);
            if (notificationQueue != null && notificationQueue.endsWith(".fifo")) {
                b.messageGroupId(event.claimId())
                .messageDeduplicationId(event.eventId());
            }
        });
    }

    @Scheduled(fixedDelay = 1000)
    public void poll() {
        for (var msg : sqs
                .receiveMessage(
                        b -> b.queueUrl(resultQueue).maxNumberOfMessages(5).waitTimeSeconds(10).visibilityTimeout(90))
                .messages()) {
            try {
                var req = json.readValue(msg.body(), AiResult.class);
                if (!validator.validate(req).isEmpty())
                    throw new IllegalArgumentException("Invalid AI message");
                service.receive(req);
                sqs.deleteMessage(b -> b.queueUrl(resultQueue).receiptHandle(msg.receiptHandle()));
            } catch (RuntimeException ex) {
                LoggerFactory.getLogger(getClass()).warn("AI message {} not acknowledged; retry/DLQ", msg.messageId());
            }
        }
    }
}

@Configuration
@Profile("aws")
class AwsSqsConfig {
    @Bean(destroyMethod = "close")
    SqsClient sqs(@Value("${app.sqs.region}") String region) {
        return SqsClient.builder().region(Region.of(region))
                .overrideConfiguration(
                        b -> b.apiCallTimeout(Duration.ofSeconds(25)).apiCallAttemptTimeout(Duration.ofSeconds(20)))
                .build();
    }
}
