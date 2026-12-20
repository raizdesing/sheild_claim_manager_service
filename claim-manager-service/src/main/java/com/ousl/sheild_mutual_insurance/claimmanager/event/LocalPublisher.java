package com.ousl.sheild_mutual_insurance.claimmanager.event;

import com.ousl.sheild_mutual_insurance.claimmanager.dto.ApiDtos.Notification;
import org.springframework.stereotype.Component;
import org.springframework.context.annotation.Profile;
import org.slf4j.LoggerFactory;

@Component
@Profile("local | test | integration | aws-standalone")
public class LocalPublisher implements NotificationPublisher {
    public void publish(Notification e) {
        LoggerFactory.getLogger(getClass()).info(
                "SIMULATED notification event={} claim={} status={} version={} email={}",
                e.eventId(), e.claimId(), e.status(), e.statusVersion(), e.email());
    }
}
