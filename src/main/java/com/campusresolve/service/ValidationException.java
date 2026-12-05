package com.campusresolve.service;

/**
 * Custom exception thrown when user input or business rules fail validation.
 */
public class ValidationException extends RuntimeException {
    public ValidationException(String message) {
        super(message);
    }
}
