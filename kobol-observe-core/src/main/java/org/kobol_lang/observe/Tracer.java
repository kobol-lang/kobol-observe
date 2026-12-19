package org.kobol_lang.observe;

/** Vendor-neutral span factory. */
public interface Tracer {
    /** Starts an internal span. */
    Span startSpan(String name);

    /** Starts a span with an explicit role. */
    Span startSpan(String name, SpanKind kind);

    /** Returns a tracer that records nothing. */
    static Tracer noop() {
        return NoopTracer.INSTANCE;
    }
}
