package com.aratkain.exception;

import com.aratkain.dto.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // ── 400 · the request body failed validation ─────────────────────────────
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
            MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(err -> {
            // A global (class-level) constraint produces an ObjectError, not a
            // FieldError. Casting it unconditionally threw a ClassCastException
            // *inside* this handler, which turned a 400 into an opaque 500.
            String field = (err instanceof FieldError)
                    ? ((FieldError) err).getField()
                    : err.getObjectName();
            fieldErrors.put(field, err.getDefaultMessage());
        });
        return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                "Please fix the errors below", fieldErrors);
    }

    // ── 400 · the request itself is malformed ───────────────────────────────
    @ExceptionHandler({
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class,
            HttpMessageNotReadableException.class})
    public ResponseEntity<ErrorResponse> handleBadRequest(Exception ex) {
        String message;
        if (ex instanceof MissingServletRequestParameterException) {
            message = "Missing required parameter '"
                    + ((MissingServletRequestParameterException) ex).getParameterName() + "'";
        } else if (ex instanceof MethodArgumentTypeMismatchException) {
            message = "Parameter '" + ((MethodArgumentTypeMismatchException) ex).getName()
                    + "' has an invalid value";
        } else {
            message = "The request body could not be read";
        }
        return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", message, null);
    }

    @ExceptionHandler(ApiException.InvalidRequestException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRequest(
            ApiException.InvalidRequestException ex) {
        return build(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", ex.getMessage(), null);
    }

    // ── 404 · missing resources ──────────────────────────────────────────────
    @ExceptionHandler(ApiException.EstablishmentNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleEstablishmentNotFound(
            ApiException.EstablishmentNotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, "ESTABLISHMENT_NOT_FOUND", ex.getMessage(), null);
    }

    // ── 500 · anything unexpected ────────────────────────────────────────────
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(Exception ex) {
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "SERVER_ERROR",
                "An unexpected error occurred. Please try again later.", null);
    }

    private ResponseEntity<ErrorResponse> build(
            HttpStatus status, String error, String message, Map<String, String> fieldErrors) {
        return ResponseEntity.status(status).body(ErrorResponses.of(
                status.value(), error, message, fieldErrors));
    }
}
