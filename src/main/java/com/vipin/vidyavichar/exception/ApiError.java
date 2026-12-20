package com.vipin.vidyavichar.exception;

import java.time.Instant;
import java.util.Map;

/**
 * Standard JSON error payload returned by GlobalExceptionHandler and security handlers
 * so clients always see the same shape for 4xx/5xx responses.
 */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors
) {
    public ApiError(Instant timestamp, int status, String error, String message, String path) {
        this(timestamp, status, error, message, path, Map.of());
    }
}
