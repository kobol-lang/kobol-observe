package org.kobol_lang.observe;

import java.util.UUID;

/**
 * Immutable correlation identifier carried across one logical operation.
 *
 * <p>The value is a caller-owned token, not necessarily a UUID. It must be
 * non-blank, must not contain whitespace, and must fit a log field. Generate a
 * random value with {@link #random()} when the caller has no upstream id.
 */
public final class CorrelationId {
    private static final int MAX_LENGTH = 128;

    private final String value;

    private CorrelationId(String value) {
        String candidate = Observe.text(value, "Correlation id");
        if (candidate.length() > MAX_LENGTH) {
            throw new IllegalArgumentException(
                "Correlation id must be at most " + MAX_LENGTH + " characters"
            );
        }
        for (int index = 0; index < candidate.length(); index++) {
            if (Character.isWhitespace(candidate.charAt(index))) {
                throw new IllegalArgumentException(
                    "Correlation id must not contain whitespace"
                );
            }
        }
        this.value = candidate;
    }

    public static CorrelationId of(String value) {
        return new CorrelationId(value);
    }

    public static CorrelationId random() {
        return new CorrelationId(UUID.randomUUID().toString());
    }

    public String value() {
        return value;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof CorrelationId)) {
            return false;
        }
        return value.equals(((CorrelationId) other).value);
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }

    @Override
    public String toString() {
        return value;
    }
}
