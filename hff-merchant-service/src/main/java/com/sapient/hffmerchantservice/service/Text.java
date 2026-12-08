package com.sapient.hffmerchantservice.service;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

/** Small helpers for user-entered search text. */
public final class Text {

    private static final int MAX_QUERY_LENGTH = 50;

    private Text() {
    }

    /**
     * Escapes every regex metacharacter so user input is matched literally by MongoDB $regex.
     * Without this, ".*" returns everything and patterns like "(a+)+$" can stall the database.
     */
    public static String escapeRegex(String input) {
        String trimmed = input == null ? "" : input.trim();
        if (trimmed.length() > MAX_QUERY_LENGTH) {
            trimmed = trimmed.substring(0, MAX_QUERY_LENGTH);
        }
        return trimmed.replaceAll("[^\\p{L}\\p{N} ]", "\\\\$0");
    }

    public static String cityKey(String city) {
        return city == null ? "" : city.trim().toLowerCase(Locale.ROOT);
    }

    /** "  new delhi " -> "New Delhi" */
    public static String displayCity(String city) {
        return Arrays.stream(cityKey(city).split("\\s+"))
                .filter(w -> !w.isEmpty())
                .map(w -> Character.toUpperCase(w.charAt(0)) + w.substring(1))
                .collect(Collectors.joining(" "));
    }
}
