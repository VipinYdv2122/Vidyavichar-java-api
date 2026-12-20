package com.vipin.vidyavichar.exception;

/**
 * Thrown when registering with an email address that already exists. Maps to HTTP 409 Conflict.
 */
public class DuplicateEmailException extends RuntimeException {
    public DuplicateEmailException(String message) {
        super(message);
    }
}
