package org.kobol_lang.observe.otel;

import org.kobol_lang.observe.AuditEvent;
import org.kobol_lang.observe.AuditOutcome;
import org.kobol_lang.observe.AuditSink;
import org.kobol_lang.observe.CorrelationId;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.logs.LogRecordBuilder;
import io.opentelemetry.api.logs.Severity;

import java.util.Map;

/** OpenTelemetry log bridge for audit events. */
public final class OtelAuditSink implements AuditSink {
    /** Attribute that carries the active correlation id. */
    public static final String CORRELATION_ATTRIBUTE = "kobol.correlation_id";

    private final io.opentelemetry.api.logs.Logger delegate;

    public OtelAuditSink(io.opentelemetry.api.logs.Logger delegate) {
        this.delegate = Otel.nonNull(delegate, "OpenTelemetry logger");
    }

    /** Builds an adapter from an OpenTelemetry instance and instrumentation name. */
    public static OtelAuditSink from(OpenTelemetry openTelemetry, String instrumentationName) {
        OpenTelemetry required = Otel.nonNull(openTelemetry, "OpenTelemetry");
        return new OtelAuditSink(
            required.getLogsBridge()
                .get(Otel.text(instrumentationName, "Instrumentation name"))
        );
    }

    @Override
    public void record(AuditEvent event) {
        AuditEvent required = Otel.nonNull(event, "Audit event");
        LogRecordBuilder builder = delegate.logRecordBuilder()
            .setEventName(required.action())
            .setTimestamp(required.occurredAt())
            .setSeverity(toSeverity(required.outcome()))
            .setBody(required.action())
            .setAttribute("kobol.audit.action", required.action())
            .setAttribute("kobol.audit.actor", required.actor())
            .setAttribute("kobol.audit.outcome", required.outcome().name());

        CorrelationId correlationId = required.correlationId();
        if (correlationId != null) {
            builder.setAttribute(CORRELATION_ATTRIBUTE, correlationId.value());
        }
        for (Map.Entry<String, String> attribute : required.attributes().entrySet()) {
            builder.setAttribute(attribute.getKey(), attribute.getValue());
        }
        builder.emit();
    }

    private static Severity toSeverity(AuditOutcome outcome) {
        switch (outcome) {
            case SUCCESS:
                return Severity.INFO;
            case DENIED:
                return Severity.WARN;
            case FAILURE:
                return Severity.ERROR;
            default:
                return Severity.INFO;
        }
    }
}
