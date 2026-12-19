package org.kobol_lang.observe;

/** Tracer that validates its input and records nothing. */
final class NoopTracer implements Tracer {
    static final Tracer INSTANCE = new NoopTracer();

    private NoopTracer() {
    }

    @Override
    public Span startSpan(String name) {
        return startSpan(name, SpanKind.INTERNAL);
    }

    @Override
    public Span startSpan(String name, SpanKind kind) {
        Observe.text(name, "Span name");
        Observe.nonNull(kind, "Span kind");
        return NoopSpan.INSTANCE;
    }

    private static final class NoopSpan implements Span {
        private static final Span INSTANCE = new NoopSpan();

        private NoopSpan() {
        }

        @Override
        public void setAttribute(String key, String value) {
            Observe.safeKey(key, "Attribute name");
            Observe.text(value, "Attribute value");
        }

        @Override
        public void setStatus(SpanStatus status) {
            Observe.nonNull(status, "Span status");
        }

        @Override
        public void recordException(Throwable error) {
            Observe.nonNull(error, "Span exception");
        }

        @Override
        public void addEvent(String name) {
            Observe.text(name, "Span event name");
        }

        @Override
        public void end() {
            // No-op.
        }
    }
}
