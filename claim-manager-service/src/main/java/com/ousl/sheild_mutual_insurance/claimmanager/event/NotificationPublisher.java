package com.ousl.sheild_mutual_insurance.claimmanager.event;

import com.ousl.sheild_mutual_insurance.claimmanager.dto.ApiDtos.Notification;

public interface NotificationPublisher {
    void publish(Notification event);
}
