package com.ousl.sheild_mutual_insurance.claimmanager.service;

import com.ousl.sheild_mutual_insurance.claimmanager.model.*;
import com.ousl.sheild_mutual_insurance.claimmanager.dto.ApiDtos.*;
import com.ousl.sheild_mutual_insurance.claimmanager.repository.*;
import com.ousl.sheild_mutual_insurance.claimmanager.client.PolicyClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ousl.sheild_mutual_insurance.claimmanager.exception.ClaimException;
import static com.ousl.sheild_mutual_insurance.claimmanager.exception.ErrorCode.*;
import java.time.Instant;
import java.util.*;

@Service
public class ClaimService {
    private final ClaimRepository claims;
    private final ClaimImageRepository images;
    private final AssessmentRepository assessments;
    private final StatusHistoryRepository history;
    private final OutboxEventRepository outbox;
    private final PolicyClient policy;

    public ClaimService(ClaimRepository c, ClaimImageRepository i, AssessmentRepository a, StatusHistoryRepository h,
            OutboxEventRepository o, PolicyClient p) {
        claims = c;
        images = i;
        assessments = a;
        history = h;
        outbox = o;
        policy = p;
    }

    @Transactional
    public Registration register(SetClaim req) {
        if (!policy.valid(req.policyId()))
            return new Registration(null, "failed", "Policy is not valid");
        var c = new Claim();
        c.claimId = UUID.randomUUID().toString();
        c.policyId = req.policyId();
        c.claimDescription = req.claimDescription();
        c.createdAt = Instant.now();
        change(c, "pending", "Policy validated", "registration");
        return new Registration(c.claimId, "pending", "Claim registered");
    }

    @Transactional(readOnly = true)
    public Validation validate(ClaimId req) {
        return new Validation(req.claimId(),
                claims.findById(req.claimId()).filter(
                        c -> StatusRules.same(c.claimStatus, "pending") || StatusRules.same(c.claimStatus, "active"))
                        .isPresent() ? "valid" : "not_valid");
    }

    @Transactional
    public ImageRegistration registerImage(RegisterImage req) {
        var c = locked(req.claimId());
        var existing = images.findById(req.imageId());
        if (existing.isPresent()) {
            if (existing.get().claimId.equals(c.claimId))
                return new ImageRegistration(c.claimId, req.imageId(), "registered");
            throw new ClaimException(IMAGE_ALREADY_REGISTERED);
        }
        if (images.findByClaimId(c.claimId).isPresent())
            throw new ClaimException(IMAGE_ALREADY_REGISTERED);
        if (!StatusRules.same(c.claimStatus, "pending"))
            throw new ClaimException(INVALID_STATUS_TRANSITION);
        var i = new ClaimImage();
        i.imageId = req.imageId();
        i.claimId = c.claimId;
        images.saveAndFlush(i);
        change(c, "active", "Image registered", "image-uploader");
        return new ImageRegistration(c.claimId, i.imageId, "registered");
    }

    @Transactional
    public AiReceipt receive(AiResult req) {
        var lookup = images.findById(req.imageId()).orElseThrow(() -> new ClaimException(IMAGE_NOT_FOUND));
        var c = locked(lookup.claimId);
        // Reload latest version using a query after acquiring the claim lock; lock
        // ordering serializes writers.
        var latest = assessments.findByImageIdAndResultVersion(req.imageId(), req.version());
        if (latest.isPresent()) {
            var a = latest.get();
            if (a.assessmentId.equals(req.assessmentId())
                    && StatusRules.same(a.assessmentStatus, req.assessmentStatus())
                    && a.reviewRequired == req.reviewRequired())
                return new AiReceipt("duplicate", c.claimStatus);
            throw new ClaimException(ASSESSMENT_CONFLICT);
        }
        if (assessments.existsById(req.assessmentId()))
            throw new ClaimException(ASSESSMENT_CONFLICT);
        // Use history of assessment versions rather than a potentially cached image
        // entity.
        int newest = assessments.maxVersion(req.imageId());
        if (req.version() < newest)
            return new AiReceipt("stale", c.claimStatus);
        if (c.manuallyResolved)
            return new AiReceipt("ignored_manually_resolved", c.claimStatus);
        if (!StatusRules.acceptsAi(c.claimStatus))
            throw new ClaimException(INVALID_STATUS_TRANSITION);
        var a = new Assessment();
        a.assessmentId = req.assessmentId();
        a.imageId = req.imageId();
        a.resultVersion = req.version();
        a.assessmentStatus = req.assessmentStatus();
        a.reviewRequired = req.reviewRequired();
        a.receivedAt = Instant.now();
        assessments.save(a);
        change(c, StatusRules.fromAssessment(req.assessmentStatus(), req.reviewRequired()),
                "Assessment " + req.assessmentStatus(), "ai-analyzer");
        return new AiReceipt("accepted", c.claimStatus);
    }

    @Transactional(readOnly = true)
    public ClaimView status(ClaimId req) {
        return view(claims.findById(req.claimId()).orElseThrow(ClaimService::missing));
    }

    @Transactional(readOnly = true)
    public List<HistoryView> history(ClaimId req) {
        if (!claims.existsById(req.claimId()))
            throw missing();
        return history.findByClaimIdOrderByStatusVersionAsc(req.claimId()).stream().map(
                h -> new HistoryView(h.previousStatus, h.newStatus, h.statusVersion, h.reason, h.source, h.changedAt))
                .toList();
    }

    @Transactional
    public ClaimView manual(UpdateStatus req) {
        var c = locked(req.claimId());
        if (c.statusVersion != req.expectedStatusVersion())
            throw new ClaimException(STALE_STATUS_VERSION);
        if (!StatusRules.manualAllowed(c.claimStatus, req.claimStatus()))
            throw new ClaimException(INVALID_STATUS_TRANSITION);
        if (StatusRules.same(req.claimStatus(), "processed"))
            c.manuallyResolved = true;
        change(c, req.claimStatus(), req.reason(), "local-reviewer");
        return view(c);
    }

    private void change(Claim c, String next, String reason, String source) {
        next = StatusRules.normalize(next);
        if (StatusRules.same(c.claimStatus, next))
            return;
        var previous = c.claimStatus;
        var now = Instant.now();
        c.claimStatus = next;
        c.updatedAt = now;
        c.statusVersion++;
        claims.save(c);
        var h = new StatusHistory();
        h.id = UUID.randomUUID().toString();
        h.claimId = c.claimId;
        h.previousStatus = previous;
        h.newStatus = next;
        h.statusVersion = c.statusVersion;
        h.reason = reason;
        h.source = source;
        h.changedAt = now;
        history.save(h);
        var e = new OutboxEvent();
        e.eventId = UUID.randomUUID().toString();
        e.claimId = c.claimId;
        e.policyId = c.policyId;
        e.status = next;
        e.statusVersion = c.statusVersion;
        e.occurredAt = now;
        e.nextAttemptAt = now;
        outbox.save(e);
    }

    private Claim locked(String id) {
        return claims.lockById(id).orElseThrow(() -> missing());
    }

    private static ClaimView view(Claim c) {
        return new ClaimView(c.claimId, c.policyId, c.claimDescription, c.claimStatus, c.statusVersion, c.createdAt,
                c.updatedAt);
    }

    private static ClaimException missing() {
        return new ClaimException(CLAIM_NOT_FOUND);
    }
}
