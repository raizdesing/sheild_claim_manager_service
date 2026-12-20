package com.ousl.sheild_mutual_insurance.claimmanager.repository;

import com.ousl.sheild_mutual_insurance.claimmanager.model.StatusHistory;
import java.util.*;
import java.time.Instant;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface StatusHistoryRepository extends JpaRepository<StatusHistory, String> {
    List<StatusHistory> findByClaimIdOrderByStatusVersionAsc(String claimId);
}
