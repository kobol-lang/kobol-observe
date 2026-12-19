package org.kobol_lang.observe.otel;

import org.kobol_lang.observe.Counter;
import org.kobol_lang.observe.Histogram;
import org.kobol_lang.observe.Meter;
import io.opentelemetry.api.OpenTelemetry;

/** OpenTelemetry meter adapter. */
public final class OtelMeter implements Meter {
    private final io.opentelemetry.api.metrics.Meter delegate;

    public OtelMeter(io.opentelemetry.api.metrics.Meter delegate) {
        this.delegate = Otel.nonNull(delegate, "OpenTelemetry meter");
    }

    /** Builds an adapter from an OpenTelemetry instance and instrumentation name. */
    public static OtelMeter from(OpenTelemetry openTelemetry, String instrumentationName) {
        OpenTelemetry required = Otel.nonNull(openTelemetry, "OpenTelemetry");
        return new OtelMeter(
            required.getMeter(Otel.text(instrumentationName, "Instrumentation name"))
        );
    }

    @Override
    public Counter counter(String name, String description) {
        return new OtelCounter(
            delegate.counterBuilder(Otel.text(name, "Counter name"))
                .setDescription(Otel.text(description, "Counter description"))
                .build()
        );
    }

    @Override
    public Histogram histogram(String name, String description) {
        return new OtelHistogram(
            delegate.histogramBuilder(Otel.text(name, "Histogram name"))
                .setDescription(Otel.text(description, "Histogram description"))
                .ofLongs()
                .build()
        );
    }
}
