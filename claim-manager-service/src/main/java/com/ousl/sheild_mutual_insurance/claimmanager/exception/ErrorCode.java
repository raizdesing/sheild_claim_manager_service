package com.ousl.sheild_mutual_insurance.claimmanager.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "Request validation failed"),
    INVALID_JSON(HttpStatus.BAD_REQUEST, "Malformed JSON or unsupported field value"),
    CLAIM_NOT_FOUND(HttpStatus.NOT_FOUND, "Claim not found"),
    IMAGE_NOT_FOUND(HttpStatus.NOT_FOUND, "Image not registered"),
    IMAGE_ALREADY_REGISTERED(HttpStatus.CONFLICT, "Conflicting image registration"),
    INVALID_STATUS_TRANSITION(HttpStatus.CONFLICT, "Invalid status transition"),
    STALE_STATUS_VERSION(HttpStatus.CONFLICT, "Claim status version is stale"),
    ASSESSMENT_CONFLICT(HttpStatus.CONFLICT, "Conflicting assessment ID or version"),
    INVALID_POLICY(HttpStatus.UNPROCESSABLE_CONTENT, "Policy is not valid"),
    DEPENDENCY_BAD_RESPONSE(HttpStatus.BAD_GATEWAY, "Invalid response from Policy Holder"),
    POLICY_SERVICE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "Policy Holder temporarily unavailable"),
    DATABASE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "Database temporarily unavailable"),
    DATA_CONFLICT(HttpStatus.CONFLICT, "Database constraint or concurrent update conflict"),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred");

    private final HttpStatus status;
    private final String message;

    ErrorCode(HttpStatus status, String message) {
        this.status = status;
        this.message = message;
    }

    public HttpStatus status() {
        return status;
    }

    public String message() {
        return message;
    }
}
