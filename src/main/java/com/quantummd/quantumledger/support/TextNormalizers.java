package com.quantummd.quantumledger.support;

import java.text.Normalizer;
import java.util.Locale;

public final class TextNormalizers {
    private TextNormalizers() {
    }

    public static String enumKey(String value) {
        String trimmed = trimToNull(value);
        return trimmed == null ? null : trimmed.toUpperCase(Locale.ROOT);
    }

    public static String matchingKeyword(String value) {
        String trimmed = trimToNull(value);
        return trimmed == null
                ? null
                : removeDiacritics(trimmed).toLowerCase(Locale.ROOT);
    }

    public static String trimmedOriginal(String value) {
        return trimToNull(value);
    }

    public static String original(String value) {
        return value;
    }

    public static String normalizeUnicodeSpaces(String value) {
        return value == null ? null : value.replaceAll("\\p{Z}", " ");
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public static String cleanEnumKey(String value) {
        return removeDiacritics(value)
                .trim()
                .toUpperCase(Locale.ROOT);
    }

    private static String removeDiacritics(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
    }
}
