package com.ousl.sheild_mutual_insurance.claimmanager;

import com.ousl.sheild_mutual_insurance.claimmanager.service.StatusRules;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StatusRulesTest {
    @Test
    void mapsAssessment() {
        assertEquals("processed", StatusRules.fromAssessment("complete", false));
        assertEquals("under_review", StatusRules.fromAssessment(" COMPLETED ", true));
        assertEquals("technical_issue", StatusRules.fromAssessment("Retryable Failure", false));
        assertEquals("technical_issue", StatusRules.fromAssessment("PERMANENT-FAILURE", false));
        assertEquals("technical_issue", StatusRules.fromAssessment("Unrecognized result text", false));
    }

    @Test
    void manualRules() {
        assertTrue(StatusRules.manualAllowed("Under Review", " PROCESSED "));
        assertFalse(StatusRules.manualAllowed("pending", "processed"));
        assertTrue(StatusRules.manualAllowed("technical-issue", "ACTIVE"));
        assertFalse(StatusRules.manualAllowed("under_review", "some other text"));
    }

    @Test
    void normalizesText() {
        assertEquals("not_valid", StatusRules.normalize("Invalid"));
        assertEquals("not_valid", StatusRules.normalize(" Not Valid "));
        assertEquals("under_review", StatusRules.normalize("UNDER---REVIEW"));
        assertTrue(StatusRules.same("Complete", "Completed"));
        assertFalse(StatusRules.same("valid", "not_valid"));
        assertEquals("", StatusRules.normalize(null));
    }
}
