package com.aratkain.exception;

import com.aratkain.dto.ErrorResponse;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Builds the single error body shape used by the whole API.
 */
public final class ErrorResponses {

    private ErrorResponses() {}

    public static ErrorResponse of(
            int status,
            String error,
            String message,
            Map<String, String> fieldErrors) {
        return ErrorResponse.builder()
                .error(error)
                .message(message)
                .fieldErrors(fieldErrors)
                .status(status)
                .timestamp(LocalDateTime.now().toString())
                .build();
    }
}
