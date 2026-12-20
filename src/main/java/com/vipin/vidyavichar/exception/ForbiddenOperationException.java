package com.vipin.vidyavichar.exception;

/**
 * Thrown when an authenticated user attempts an action outside their role or ownership. Maps to HTTP 403.
 */
public class ForbiddenOperationException extends RuntimeException {
    public ForbiddenOperationException(String message) {
        super(message);
    }
}
