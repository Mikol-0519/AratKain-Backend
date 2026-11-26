package com.aratkain.dto;

import lombok.*;

import java.util.Map;

/**
 * The single error body shape returned by the whole API.
 *
 * It used to live inside {@code AuthDtos}, which went away with the
 * backend's own auth endpoints. It is the one DTO the error handling still
 * needs, so it gets its own file.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ErrorResponse {
    private String error;
    private String message;
    private Map<String, String> fieldErrors;
    private int status;
    private String timestamp;
}
