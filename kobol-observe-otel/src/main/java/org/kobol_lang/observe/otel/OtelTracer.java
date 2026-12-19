package org.kobol_lang.observe.otel;

import org.kobol_lang.observe.Correlation;
import org.kobol_lang.observe.CorrelationId;
import org.kobol_lang.observe.Span;
import org.kobol_lang.observe.SpanKind;
import org.kobol_lang.observe.Tracer;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.trace.SpanBuilder;

/** OpenTelemetry tracer adapter that stamps the current correlation id. */
public final class OtelTracer implements Tracer {
    /** Attribute that carries the active correlation id on every new span. */
    public static final String CORRELATION_ATTRIBUTE = "kobol.correlation_id";

    private final io.opentelemetry.api.trace.Tracer delegate;

    public OtelTracer(io.opentelemetry.api.trace.Tracer delegate) {
        this.delegate = Otel.nonNull(delegate, "OpenTelemetry tracer");
    }

    /** Builds an adapter from an OpenTelemetry instance and instrumentation name. */
    public static OtelTracer from(OpenTelemetry openTelemetry, String instrumentationName) {
        OpenTelemetry required = Otel.nonNull(openTelemetry, "OpenTelemetry");
        return new OtelTracer(
            required.getTracer(Otel.text(instrumentationName, "Instrumentation name"))
        );
    }

    @Override
    public Span startSpan(String name) {
        return startSpan(name, SpanKind.INTERNAL);
    }

    @Override
    public Span startSpan(String name, SpanKind kind) {
        SpanBuilder builder = delegate
            .spanBuilder(Otel.text(name, "Span name"))
            .setSpanKind(toOtelKind(Otel.nonNull(kind, "Span kind")));

        CorrelationId correlationId = Correlation.current();
        if (correlationId != null) {
            builder.setAttribute(CORRELATION_ATTRIBUTE, correlationId.value());
        }

        return new OtelSpan(builder.startSpan());
    }

    private static io.opentelemetry.api.trace.SpanKind toOtelKind(SpanKind kind) {
        switch (kind) {
            case SERVER:
                return io.opentelemetry.api.trace.SpanKind.SERVER;
            case CLIENT:
                return io.opentelemetry.api.trace.SpanKind.CLIENT;
            case PRODUCER:
                return io.opentelemetry.api.trace.SpanKind.PRODUCER;
            case CONSUMER:
                return io.opentelemetry.api.trace.SpanKind.CONSUMER;
            case INTERNAL:
                return io.opentelemetry.api.trace.SpanKind.INTERNAL;
            default:
                return io.opentelemetry.api.trace.SpanKind.INTERNAL;
        }
    }
}
