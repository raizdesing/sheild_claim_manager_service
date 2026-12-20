package com.ousl.sheild_mutual_insurance.claimmanager.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "claims")
public class Claim {
    @Id
    @Column(length = 36)
    public String claimId;
    @Column(nullable = false, length = 100)
    public String policyId;
    @Column(nullable = false, length = 4000)
    public String claimDescription;
    @Column(nullable = false)
    public String claimStatus;
    @Column(nullable = false)
    public Instant createdAt;
    @Column(nullable = false)
    public Instant updatedAt;
    @Column(nullable = false)
    public long statusVersion;
    @Column(nullable = false)
    public boolean manuallyResolved;

    public Claim() {
    }

}
