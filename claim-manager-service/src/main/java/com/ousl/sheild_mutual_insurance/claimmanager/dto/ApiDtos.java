package com.ousl.sheild_mutual_insurance.claimmanager.dto;

import jakarta.validation.constraints.*;
import java.time.Instant;
import com.fasterxml.jackson.annotation.JsonProperty;

public final class ApiDtos {
    private ApiDtos() {
    }

    public record SetClaim(
            @NotBlank @Size(max = 100) String policyId,
            @NotBlank @Size(max = 4000) String claimDescription) {
    }

    public record ClaimId(
            @NotBlank @Size(max = 36) String claimId) {
    }

    public record RegisterImage(
            @NotBlank @Size(max = 36) String claimId,
            @NotBlank @Size(max = 100) String imageId) {
    }

    public record UpdateStatus(
            @NotBlank @Size(max = 36) String claimId,
            @NotBlank @Size(max = 255) String claimStatus,
            @NotBlank @Size(max = 500) String reason,
            @NotNull @Positive Long expectedStatusVersion) {
    }

    public record AiResult(
            @NotBlank @Size(max = 100) String imageId,
            @NotBlank @Size(max = 100) String assessmentId,
            @NotBlank @Size(max = 255) String assessmentStatus,
            @NotNull @Positive Integer version,
            @NotNull Boolean reviewRequired) {
    }

    public record Registration(String claimId, String claimStatus, String message) {
    }

    public record Validation(String claimId, String status) {
    }

    public record ImageRegistration(String claimId, String imageId, String status) {
    }

    public record ClaimView(String claimId, String policyId, String claimDescription, String claimStatus,
            long statusVersion, Instant createdAt, Instant updatedAt) {
    }

    public record HistoryView(String previousStatus, String newStatus, long statusVersion, String reason, String source,
            Instant changedAt) {
    }

    public record PolicyRequest(String policyId) {
    }

    public record PolicyValidation(String policyId, String status) {
    }

    public record CustomerEmail(String policyId, String email) {
    }

    public record Notification(String eventId, String claimId, String status, String email, long statusVersion,
            Instant occurredAt) {
    }

    public record ClaimStatusNotificationPayload(
        @JsonProperty("claim_id") String claimId,
        @JsonProperty("status") String status,
        @JsonProperty("email") String email) {
    }

    public record AiReceipt(String result, String claimStatus) {
    }

    

}
