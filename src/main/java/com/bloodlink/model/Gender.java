package com.bloodlink.model;

public enum Gender {
    FEMALE("Female"),
    MALE("Male"),
    OTHER("Other");

    private final String displayName;

    Gender(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
