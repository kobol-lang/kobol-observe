package org.kobol_lang.observe;

/** Stable diagnostic codes emitted by observe contracts and adapters. */
public final class ObserveCodes {
    /** A caller supplied an invalid value. */
    public static final String INVALID_ARGUMENT = "INVALID_ARGUMENT";
    /** A health probe failed. */
    public static final String HEALTH_CHECK_FAILED = "HEALTH_CHECK_FAILED";
    /** An audit sink rejected or failed to record an event. */
    public static final String AUDIT_SINK_FAILED = "AUDIT_SINK_FAILED";

    private ObserveCodes() {
    }
}
