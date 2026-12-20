package com.ousl.sheild_mutual_insurance.claimmanager.repository;

import com.ousl.sheild_mutual_insurance.claimmanager.model.ClaimImage;
import java.util.*;
import java.time.Instant;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface ClaimImageRepository extends JpaRepository<ClaimImage, String> {
    Optional<ClaimImage> findByClaimId(String claimId);
}
