package com.ousl.sheild_mutual_insurance.claimmanager.event;

import com.ousl.sheild_mutual_insurance.claimmanager.repository.OutboxEventRepository;
import com.ousl.sheild_mutual_insurance.claimmanager.client.PolicyClient;
import com.ousl.sheild_mutual_insurance.claimmanager.dto.ApiDtos.Notification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.scheduling.annotation.Scheduled;
import org.slf4j.LoggerFactory;
import java.time.Instant;

@Service
public class OutboxRelay {
    private final OutboxEventRepository repo;
    private final OutboxWorker worker;

    public OutboxRelay(OutboxEventRepository repo, OutboxWorker worker) {
        this.repo = repo;
        this.worker = worker;
    }

    @Scheduled(fixedDelayString = "${app.outbox.delay-ms:2000}")
    public void tick() {
        for (var event : repo
                .findTop20ByPublishedAtIsNullAndNextAttemptAtLessThanEqualOrderByOccurredAtAsc(Instant.now())) {
            try {
                worker.send(event.eventId);
            } catch (RuntimeException ex) {
                //LoggerFactory.getLogger(getClass()).warn("Outbox worker failed for {}", event.eventId);
                LoggerFactory.getLogger(getClass()).warn("Outbox worker failed for {}: {}", event.eventId, ex.getMessage());
            }
        }
    }
}

@Service
class OutboxWorker {
    private final OutboxEventRepository repo;
    private final PolicyClient policy;
    private final NotificationPublisher publisher;

    OutboxWorker(OutboxEventRepository r, PolicyClient p, NotificationPublisher n) {
        repo = r;
        policy = p;
        publisher = n;
    }

    @Transactional
    public void send(String id) {
        var e = repo.lockById(id).orElseThrow();
        if (e.publishedAt != null || e.nextAttemptAt.isAfter(Instant.now()))
            return;
        e.attempts++;
        try {
            publisher.publish(new Notification(e.eventId, e.claimId, e.status, policy.email(e.policyId),
                    e.statusVersion, e.occurredAt));
            e.publishedAt = Instant.now();
        } catch (RuntimeException ex) {
            e.nextAttemptAt = Instant.now().plusSeconds(Math.min(300, 1L << Math.min(e.attempts, 8)));
            LoggerFactory.getLogger(getClass()).warn("Notification event {} failed ({}); retry scheduled", id, ex.getMessage());
        }
    }
}
