package org.kobol_lang.observe;

/** Destination for audit events. */
public interface AuditSink {
    /** Records one event. Implementations must not log the event body elsewhere. */
    void record(AuditEvent event);

    /** Returns a sink that discards events. */
    static AuditSink noop() {
        return NoopAuditSink.INSTANCE;
    }
}
