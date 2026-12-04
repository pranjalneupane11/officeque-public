package edu.ysu.officeque.service;

/** Small input-validation helpers shared by services (NFR-05). */
public final class Text {
    private Text() { }

    public static String required(String input, int max, String field) {
        if (input == null || input.isBlank()) throw new IllegalArgumentException(field + " is required");
        String value = input.trim();
        if (value.length() > max) throw new IllegalArgumentException(field + " must be " + max + " characters or fewer");
        return value;
    }

    public static String optional(String input, int max) {
        if (input == null || input.isBlank()) return null;
        String value = input.trim();
        if (value.length() > max) throw new IllegalArgumentException("Text must be " + max + " characters or fewer");
        return value;
    }
}
