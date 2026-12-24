package com.courseqa.exception;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Uniform JSON error body returned by the API.
 */
public record ApiError(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        Map<String, String> fieldErrors,
        String path
) {
}
