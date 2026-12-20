package com.ousl.sheild_mutual_insurance.claimmanager.model;

import jakarta.persistence.*;

@Entity
@Table(name = "claim_images")
public class ClaimImage {
    @Id
    @Column(length = 100)
    public String imageId;
    @Column(nullable = false, length = 36, unique = true)
    public String claimId;

    public ClaimImage() {
    }


    
}
