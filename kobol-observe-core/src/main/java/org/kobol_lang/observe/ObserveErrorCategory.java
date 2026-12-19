package org.kobol_lang.observe;

/** Named category for an observe failure. */
public enum ObserveErrorCategory {
    /** A caller supplied an invalid value or configuration. */
    CONFIGURATION,
    /** The operation failed but a later retry may succeed. */
    RUNTIME,
    /** The operation cannot succeed without an external change. */
    TERMINAL
}
