package org.kobol_lang.observe.otel;

/** Validation helpers for the OpenTelemetry bridge. */
final class Otel {
    private Otel() {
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
}
