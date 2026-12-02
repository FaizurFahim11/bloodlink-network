package com.bloodlink.util;

/** Thrown for invalid user input or a business-rule violation; shown to the user as-is. */
public class ValidationException extends RuntimeException {

    public ValidationException(String message) {
        super(message);
    }
}
