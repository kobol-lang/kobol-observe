package org.kobol_lang.observe;

/** Outcome recorded on a span. */
public enum SpanStatus {
    /** The operation did not set an outcome. */
    UNSET,
    /** The operation completed successfully. */
    OK,
    /** The operation failed. */
    ERROR
}
