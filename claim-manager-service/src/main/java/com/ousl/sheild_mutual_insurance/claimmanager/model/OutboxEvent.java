package com.ousl.sheild_mutual_insurance.claimmanager.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "outbox_events")
public class OutboxEvent {
    @Id
    @Column(length = 36)
    public String eventId;
    @Column(nullable = false, length = 36)
    public String claimId;
    @Column(nullable = false, length = 100)
    public String policyId;
    @Column(nullable = false)
    public String status;
    @Column(nullable = false)
    public long statusVersion;
    @Column(nullable = false)
    public Instant occurredAt;
    public Instant publishedAt;
    @Column(nullable = false)
    public Instant nextAttemptAt;
    @Column(nullable = false)
    public int attempts;

    public OutboxEvent() {
    }
}
