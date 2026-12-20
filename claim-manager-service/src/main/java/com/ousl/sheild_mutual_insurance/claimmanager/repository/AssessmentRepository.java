package com.ousl.sheild_mutual_insurance.claimmanager.repository;

import com.ousl.sheild_mutual_insurance.claimmanager.model.Assessment;
import java.util.*;
import java.time.Instant;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface AssessmentRepository extends JpaRepository<Assessment, String> {
    Optional<Assessment> findByImageIdAndResultVersion(String imageId, int version);

    @Query("select coalesce(max(a.resultVersion),0) from Assessment a where a.imageId = :id")
    int maxVersion(@Param("id") String imageId);
}
