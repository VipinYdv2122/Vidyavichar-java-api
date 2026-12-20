package com.vipin.vidyavichar.exception;

/**
 * Thrown when a requested question lifecycle transition or edit/delete violates the current state.
 * Maps to HTTP 409 Conflict.
 */
public class InvalidStatusTransitionException extends RuntimeException {
    public InvalidStatusTransitionException(String message) {
        super(message);
    }
}
