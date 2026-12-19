package org.kobol_lang.observe.otel;

import org.kobol_lang.observe.Span;
import org.kobol_lang.observe.SpanStatus;
import io.opentelemetry.api.trace.StatusCode;

import java.util.concurrent.atomic.AtomicBoolean;

/** OpenTelemetry span adapter. */
final class OtelSpan implements Span {
    private final io.opentelemetry.api.trace.Span delegate;
    private final AtomicBoolean ended = new AtomicBoolean(false);

    OtelSpan(io.opentelemetry.api.trace.Span delegate) {
        this.delegate = Otel.nonNull(delegate, "OpenTelemetry span");
    }

    @Override
    public void setAttribute(String key, String value) {
        delegate.setAttribute(
            org.kobol_lang.observe.TelemetryKeys.requireSafe(Otel.text(key, "Attribute name")),
            Otel.text(value, "Attribute value")
        );
    }

    @Override
    public void setStatus(SpanStatus status) {
        delegate.setStatus(toOtelStatus(Otel.nonNull(status, "Span status")));
    }

    @Override
    public void recordException(Throwable error) {
        delegate.recordException(Otel.nonNull(error, "Span exception"));
    }

    @Override
    public void addEvent(String name) {
        delegate.addEvent(Otel.text(name, "Span event name"));
    }

    @Override
    public void end() {
        if (ended.compareAndSet(false, true)) {
            delegate.end();
        }
    }

    private static StatusCode toOtelStatus(SpanStatus status) {
        switch (status) {
            case OK:
                return StatusCode.OK;
            case ERROR:
                return StatusCode.ERROR;
            case UNSET:
                return StatusCode.UNSET;
            default:
                return StatusCode.UNSET;
        }
    }
}
