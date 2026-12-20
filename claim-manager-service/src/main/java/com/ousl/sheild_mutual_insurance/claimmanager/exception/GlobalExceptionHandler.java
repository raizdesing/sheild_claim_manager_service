package com.ousl.sheild_mutual_insurance.claimmanager.exception;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.TransientDataAccessResourceException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ClaimException.class)
    public ResponseEntity<Object> handleClaim(ClaimException ex, WebRequest request) {
        return respond(ex, ex.code(), request);
    }

    @ExceptionHandler({ DataAccessResourceFailureException.class,
            TransientDataAccessResourceException.class, CannotCreateTransactionException.class })
    public ResponseEntity<Object> handleDatabase(Exception ex, WebRequest request) {
        return respond(ex, ErrorCode.DATABASE_UNAVAILABLE, request);
    }

    @ExceptionHandler({ DataIntegrityViolationException.class, OptimisticLockingFailureException.class,
            PessimisticLockingFailureException.class })
    public ResponseEntity<Object> handleConflict(Exception ex, WebRequest request) {
        return respond(ex, ErrorCode.DATA_CONFLICT, request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpected(Exception ex, WebRequest request) {
        return respond(ex, ErrorCode.INTERNAL_SERVER_ERROR, request);
    }

    private ResponseEntity<Object> respond(Exception ex, ErrorCode code, WebRequest request) {
        return handleExceptionInternal(ex, null, new HttpHeaders(), code.status(), request);
    }

    // Preserve MVC status codes and headers, such as the Allow header for HTTP 405.
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object ignored,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String code = "HTTP_" + status.value();
        String message = "Request could not be completed";
        Map<String, String> fields = new TreeMap<>();
        ErrorCode mapped = null;
        if (ex instanceof ClaimException ce) {
            mapped = ce.code();
        } else if (ex instanceof MethodArgumentNotValidException validation) {
            mapped = ErrorCode.INVALID_REQUEST;
            validation.getBindingResult().getFieldErrors().forEach(error -> {
                // Do not echo rejected values or custom validation messages containing user
                // input.
                String field = error.getField().replaceAll("([a-z0-9])([A-Z])", "$1_$2").toLowerCase(Locale.ROOT);
                fields.putIfAbsent(field, switch (String.valueOf(error.getCode())) {
                    case "NotBlank", "NotNull" -> "is required";
                    case "Size" -> "has an invalid length";
                    case "Positive" -> "must be positive";
                    default -> "is invalid";
                });
            });
        } else if (ex instanceof HttpMessageNotReadableException) {
            mapped = ErrorCode.INVALID_JSON;
        } else if (ex instanceof DataAccessResourceFailureException
                || ex instanceof TransientDataAccessResourceException
                || ex instanceof CannotCreateTransactionException) {
            mapped = ErrorCode.DATABASE_UNAVAILABLE;
        } else if (ex instanceof DataIntegrityViolationException || ex instanceof OptimisticLockingFailureException
                || ex instanceof PessimisticLockingFailureException) {
            mapped = ErrorCode.DATA_CONFLICT;
        } else if (status.value() == 500) {
            mapped = ErrorCode.INTERNAL_SERVER_ERROR;
        }
        if (mapped != null) {
            code = mapped.name();
            message = mapped.message();
        }
        String errorId = UUID.randomUUID().toString();
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("timestamp", Instant.now().toString());
        response.put("status", status.value());
        response.put("error_code", code);
        response.put("message", message);
        response.put("error_id", errorId);
        response.put("field_errors", fields);
        // Do not log bodies, credentials, customer data or exception messages that may
        // contain them.
        if (status.is5xxServerError())
            LOG.error("Request failure error_id={} code={} type={}", errorId, code, ex.getClass().getName());
        else
            LOG.debug("Request rejected error_id={} code={}", errorId, code);
        return super.handleExceptionInternal(ex, response, headers, status, request);
    }
}
