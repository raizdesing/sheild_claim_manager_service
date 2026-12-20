package com.ousl.sheild_mutual_insurance.claimmanager.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "claim_status_history", uniqueConstraints = @UniqueConstraint(columnNames = { "claim_id",
        "status_version" }))
public class StatusHistory {
    @Id
    @Column(length = 36)
    public String id;
    @Column(name = "claim_id", nullable = false, length = 36)
    public String claimId;
    public String previousStatus;
    @Column(nullable = false)
    public String newStatus;
    @Column(name = "status_version", nullable = false)
    public long statusVersion;
    @Column(nullable = false, length = 500)
    public String reason;
    @Column(nullable = false, length = 100)
    public String source;
    @Column(nullable = false)
    public Instant changedAt;

    public StatusHistory() {
    }
}
