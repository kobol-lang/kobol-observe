package org.kobol_lang.observe;

/** Result of an audited action. */
public enum AuditOutcome {
    /** The action completed. */
    SUCCESS,
    /** The action was refused by policy. */
    DENIED,
    /** The action failed. */
    FAILURE
}
