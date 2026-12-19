package org.kobol_lang.observe;

/** Sink that validates its input and discards events. */
final class NoopAuditSink implements AuditSink {
    static final AuditSink INSTANCE = new NoopAuditSink();

    private NoopAuditSink() {
    }

    @Override
    public void record(AuditEvent event) {
        Observe.nonNull(event, "Audit event");
    }
}
