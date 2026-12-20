package com.ousl.sheild_mutual_insurance.claimmanager.repository;

import com.ousl.sheild_mutual_insurance.claimmanager.model.OutboxEvent;
import java.util.*;
import java.time.Instant;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, String> {
    List<OutboxEvent> findTop20ByPublishedAtIsNullAndNextAttemptAtLessThanEqualOrderByOccurredAtAsc(Instant now);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from OutboxEvent e where e.eventId = :id")
    Optional<OutboxEvent> lockById(@Param("id") String id);
}
