package org.kobol_lang.observe;

/**
 * One timed unit of work in a trace.
 *
 * <p>A span is mutable until {@link #end()} and must be ended in a
 * {@code finally} block. Attribute values must never carry a password, token,
 * cookie, or other secret.
 */
public interface Span {
    /** Adds one string attribute. A repeated key replaces the earlier value. */
    void setAttribute(String key, String value);

    /** Records the span outcome. */
    void setStatus(SpanStatus status);

    /** Records an exception as a span event. */
    void recordException(Throwable error);

    /** Adds a named event with no attributes. */
    void addEvent(String name);

    /** Ends the span. Calling it more than once has no effect. */
    void end();
}
