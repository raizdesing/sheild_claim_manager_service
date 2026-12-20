package com.ousl.sheild_mutual_insurance.claimmanager.repository;

import com.ousl.sheild_mutual_insurance.claimmanager.model.Claim;
import java.util.*;
import java.time.Instant;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface ClaimRepository extends JpaRepository<Claim, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Claim c where c.claimId = :id")
    Optional<Claim> lockById(@Param("id") String id);
}
