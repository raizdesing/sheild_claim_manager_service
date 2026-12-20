package com.ousl.sheild_mutual_insurance.claimmanager.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "assessments", uniqueConstraints = @UniqueConstraint(columnNames = { "image_id", "result_version" }))
public class Assessment {
    @Id
    @Column(length = 100)
    public String assessmentId;
    @Column(name = "image_id", nullable = false, length = 100)
    public String imageId;
    @Column(name = "result_version", nullable = false)
    public int resultVersion;
    @Column(nullable = false)
    public String assessmentStatus;
    @Column(nullable = false)
    public boolean reviewRequired;
    @Column(nullable = false)
    public Instant receivedAt;

    public Assessment() {
    }
}
