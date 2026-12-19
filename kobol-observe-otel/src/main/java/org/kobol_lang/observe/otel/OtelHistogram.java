package org.kobol_lang.observe.otel;

import org.kobol_lang.observe.Histogram;

/** OpenTelemetry long-histogram adapter. */
final class OtelHistogram implements Histogram {
    private final io.opentelemetry.api.metrics.LongHistogram delegate;

    OtelHistogram(io.opentelemetry.api.metrics.LongHistogram delegate) {
        this.delegate = Otel.nonNull(delegate, "OpenTelemetry histogram");
    }

    @Override
    public void record(long value) {
        delegate.record(value);
    }
}
