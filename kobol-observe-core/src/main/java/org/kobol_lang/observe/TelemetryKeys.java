package org.kobol_lang.observe;

import java.util.Locale;

/**
 * Guards telemetry attribute keys against secret and credential names.
 *
 * <p>Traces, metrics, audit events, and logs must never carry a password,
 * token, cookie, or authorization value. The check is intentionally
 * conservative; rename a benign key rather than weaken the guard.
 */
public final class TelemetryKeys {
    private static final String[] SENSITIVE_MARKERS = {
        "password",
        "passwd",
        "secret",
        "credential",
        "authorization",
        "api_key",
        "apikey",
        "private_key",
        "privatekey",
        "access_token",
        "refresh_token",
        "id_token",
        "bearer",
        "cookie",
        "session_id"
    };

    private TelemetryKeys() {
    }

    /** True when the key names a secret or credential value. */
    public static boolean isSensitive(String key) {
        if (key == null) {
            return false;
        }
        String lower = key.toLowerCase(Locale.ROOT);
        for (String marker : SENSITIVE_MARKERS) {
            if (lower.contains(marker)) {
                return true;
            }
        }
        return false;
    }

    /** Returns the key, or throws when the key names a secret value. */
    public static String requireSafe(String key) {
        if (key == null || key.trim().isEmpty()) {
            throw new IllegalArgumentException("Attribute key is required");
        }
        if (isSensitive(key)) {
            throw new IllegalArgumentException(
                "Attribute key must not name a sensitive value: " + key
            );
        }
        return key;
    }
}
