package com.ousl.sheild_mutual_insurance.claimmanager;

import com.ousl.sheild_mutual_insurance.claimmanager.dto.ApiDtos.*;
import com.ousl.sheild_mutual_insurance.claimmanager.service.ClaimService;
import com.ousl.sheild_mutual_insurance.claimmanager.repository.OutboxEventRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = { "spring.datasource.url=jdbc:h2:mem:claims;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop",
        "eureka.client.enabled=false", "spring.cloud.discovery.enabled=false", "app.outbox.delay-ms=600000" })
@ActiveProfiles("test")
class ClaimWorkflowTest {
    @Autowired
    ClaimService service;
    @Autowired
    OutboxEventRepository outbox;

    @Test
    void fullLifecycleAndIdempotency() {
        var r = service.register(new SetClaim("POL-1001", "Damage description"));
        var id = r.claimId();
        var key = new ClaimId(id);
        assertEquals("pending", r.claimStatus());
        assertEquals("valid", service.validate(key).status());
        service.registerImage(new RegisterImage(id, "IMG-test-1"));
        service.registerImage(new RegisterImage(id, "IMG-test-1"));
        assertEquals("active", service.status(key).claimStatus());
        assertThrows(ResponseStatusException.class, () -> service.registerImage(new RegisterImage(id, "IMG-other")));
        var fail = new AiResult("IMG-test-1", "A-test-1", " Retryable Failure ", 1, false);
        assertEquals("technical_issue", service.receive(fail).claimStatus());
        assertEquals("duplicate",
                service.receive(new AiResult("IMG-test-1", "A-test-1", "retryable_failure", 1, false)).result());
        var review = new AiResult("IMG-test-1", "A-test-3", "COMPLETED", 3, true);
        assertEquals("under_review", service.receive(review).claimStatus());
        assertEquals("stale",
                service.receive(new AiResult("IMG-test-1", "A-test-2", "permanent_failure", 2, false)).result());
        assertThrows(ResponseStatusException.class,
                () -> service.manual(new UpdateStatus(id, "pending", "Invalid", 4L)));
        assertThrows(ResponseStatusException.class,
                () -> service.manual(new UpdateStatus(id, "processed", "Stale", 3L)));
        assertEquals("processed", service.manual(new UpdateStatus(id, " PROCESSED ", "Reviewed", 4L)).claimStatus());
        assertEquals("ignored_manually_resolved",
                service.receive(new AiResult("IMG-test-1", "A-test-4", "complete", 4, true)).result());
        assertEquals(5, service.history(key).size());
        assertEquals(5, outbox.findAll().stream().filter(e -> e.claimId.equals(id)).count());
    }

    @Test
    void invalidPolicy() {
        var r = service.register(new SetClaim("INVALID", "Invalid policy example"));
        assertNull(r.claimId());
        assertEquals("failed", r.claimStatus());
    }

    @Test
    void automaticCompletion() {
        var id = service.register(new SetClaim("POL-1002", "Another claim")).claimId();
        service.registerImage(new RegisterImage(id, "IMG-test-2"));
        assertEquals("processed",
                service.receive(new AiResult("IMG-test-2", "A-test-5", "complete", 1, false)).claimStatus());
    }

    @Test
    void freeTextAssessmentAndUnknownManualStatus() {
        var id = service.register(new SetClaim("POL-1001", "Free text test")).claimId();
        service.registerImage(new RegisterImage(id, "IMG-test-free-text"));
        assertEquals("technical_issue", service.receive(
                new AiResult("IMG-test-free-text", "A-test-free-text", "Unexpected analyzer response", 1, false))
                .claimStatus());
        assertThrows(ResponseStatusException.class,
                () -> service.manual(new UpdateStatus(id, "Any unknown status", "Review", 3L)));
        assertEquals("technical_issue", service.status(new ClaimId(id)).claimStatus());
    }
}
