package org.kobol_lang.observe;

/** Vendor-neutral role of a span in a trace. */
public enum SpanKind {
    /** A unit of work that stays inside one process. */
    INTERNAL,
    /** A span that handles an inbound request. */
    SERVER,
    /** A span that calls another service. */
    CLIENT,
    /** A span that sends a message. */
    PRODUCER,
    /** A span that receives a message. */
    CONSUMER
}
