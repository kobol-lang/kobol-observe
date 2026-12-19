package org.kobol_lang.observe;

/** Validation helpers shared by observe contracts. */
final class Observe {
    private Observe() {
    }

    static String text(String value, String name) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(name + " is required");
        }
        return value;
    }

    static <T> T nonNull(T value, String name) {
        if (value == null) {
            throw new NullPointerException(name + " is required");
        }
        return value;
    }

    static String safeKey(String key, String name) {
        return TelemetryKeys.requireSafe(text(key, name));
    }
}
