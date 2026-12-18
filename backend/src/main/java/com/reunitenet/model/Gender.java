package com.reunitenet.model;

/** Gender as recorded by facilities. Facilities use different codes, so parsing is lenient. */
public enum Gender {
    MALE, FEMALE, OTHER, UNKNOWN;

    /** Accepts codes such as "M", "F", "male", "Female", "X" or blank. */
    public static Gender fromCode(String code) {
        if (code == null || code.isBlank()) return UNKNOWN;
        return switch (Character.toUpperCase(code.trim().charAt(0))) {
            case 'M' -> MALE;
            case 'F' -> FEMALE;
            case 'O', 'X' -> OTHER;
            default -> UNKNOWN;
        };
    }
}
