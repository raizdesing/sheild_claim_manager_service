package com.ousl.sheild_mutual_insurance.claimmanager.exception;

import org.springframework.web.server.ResponseStatusException;

/** A business or integration failure with a stable, safe API error code. */
public class ClaimException extends ResponseStatusException {
    private final ErrorCode code;

    public ClaimException(ErrorCode code) {
        this(code, null);
    }

    public ClaimException(ErrorCode code, Throwable cause) {
        super(code.status(), code.message(), cause);
        this.code = code;
    }

    public ErrorCode code() {
        return code;
    }
}
