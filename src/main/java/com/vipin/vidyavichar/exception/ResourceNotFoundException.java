package com.vipin.vidyavichar.exception;

/**
 * Thrown when a requested entity (e.g., question or user) does not exist. Maps to HTTP 404.
 */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
