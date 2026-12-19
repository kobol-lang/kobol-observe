package org.kobol_lang.observe.otel;

import org.kobol_lang.observe.AuditSink;
import org.kobol_lang.observe.Meter;
import org.kobol_lang.observe.Tracer;
import io.opentelemetry.api.OpenTelemetry;

/** One instrumentation scope for the trace, metric, and audit bridges. */
public final class OtelObserve {
    private final Tracer tracer;
    private final Meter meter;
    private final AuditSink auditSink;

    private OtelObserve(Tracer tracer, Meter meter, AuditSink auditSink) {
        this.tracer = tracer;
        this.meter = meter;
        this.auditSink = auditSink;
    }

    /** Builds all bridges from one OpenTelemetry instance and scope name. */
    public static OtelObserve from(OpenTelemetry openTelemetry, String instrumentationName) {
        OpenTelemetry required = Otel.nonNull(openTelemetry, "OpenTelemetry");
        String name = Otel.text(instrumentationName, "Instrumentation name");
        return new OtelObserve(
            OtelTracer.from(required, name),
            OtelMeter.from(required, name),
            OtelAuditSink.from(required, name)
        );
    }

    public Tracer tracer() {
        return tracer;
    }

    public Meter meter() {
        return meter;
    }

    public AuditSink auditSink() {
        return auditSink;
    }
}
