package org.kobol_lang.observe.otel;

import org.kobol_lang.observe.Counter;

/** OpenTelemetry long-counter adapter. */
final class OtelCounter implements Counter {
    private final io.opentelemetry.api.metrics.LongCounter delegate;

    OtelCounter(io.opentelemetry.api.metrics.LongCounter delegate) {
        this.delegate = Otel.nonNull(delegate, "OpenTelemetry counter");
    }

    @Override
    public void add(long value) {
        if (value < 0L) {
            throw new IllegalArgumentException("Counter delta must be non-negative");
        }
        delegate.add(value);
    }
}
