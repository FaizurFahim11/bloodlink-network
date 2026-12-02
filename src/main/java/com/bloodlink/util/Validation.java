package com.bloodlink.util;

import java.time.LocalDate;
import java.util.regex.Pattern;

/** Input validation helpers; failures raise ValidationException with a user-facing message. */
public final class Validation {

    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final Pattern PHONE = Pattern.compile("^[0-9+()\\-\\s]{7,20}$");
    private static final Pattern NAME = Pattern.compile("^[\\p{L} .'-]{1,60}$");
    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9_.]{3,30}$");

    private Validation() {
    }

    public static String required(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(field + " is required.");
        }
        return value.trim();
    }

    public static String maxLength(String value, int max, String field) {
        if (value != null && value.length() > max) {
            throw new ValidationException(field + " must be at most " + max + " characters.");
        }
        return value;
    }

    public static String name(String value, String field) {
        String v = required(value, field);
        if (!NAME.matcher(v).matches()) {
            throw new ValidationException(field + " may only contain letters, spaces, apostrophes and hyphens.");
        }
        return v;
    }

    public static String optionalEmail(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String v = value.trim();
        if (!EMAIL.matcher(v).matches()) {
            throw new ValidationException("Email address is not valid.");
        }
        return v;
    }

    public static String optionalPhone(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String v = value.trim();
        if (!PHONE.matcher(v).matches()) {
            throw new ValidationException("Phone number must be 7-20 digits (spaces, +, -, ( ) allowed).");
        }
        return v;
    }

    public static String username(String value) {
        String v = required(value, "Username");
        if (!USERNAME.matcher(v).matches()) {
            throw new ValidationException("Username must be 3-30 letters, digits, '_' or '.'.");
        }
        return v;
    }

    public static String password(String value) {
        if (value == null || value.length() < 6) {
            throw new ValidationException("Password must be at least 6 characters.");
        }
        return value;
    }

    public static int range(int value, int min, int max, String field) {
        if (value < min || value > max) {
            throw new ValidationException(field + " must be between " + min + " and " + max + ".");
        }
        return value;
    }

    public static LocalDate pastDate(LocalDate value, String field) {
        if (value == null) {
            throw new ValidationException(field + " is required.");
        }
        if (value.isAfter(LocalDate.now())) {
            throw new ValidationException(field + " cannot be in the future.");
        }
        return value;
    }

    public static <T> T selected(T value, String field) {
        if (value == null) {
            throw new ValidationException("Please select " + field + ".");
        }
        return value;
    }
}
