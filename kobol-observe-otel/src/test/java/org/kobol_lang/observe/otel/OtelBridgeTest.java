package org.kobol_lang.observe.otel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.kobol_lang.observe.AuditEvent;
import org.kobol_lang.observe.AuditOutcome;
import org.kobol_lang.observe.AuditSink;
import org.kobol_lang.observe.Correlation;
import org.kobol_lang.observe.CorrelationId;
import org.kobol_lang.observe.Counter;
import org.kobol_lang.observe.Span;
import org.kobol_lang.observe.SpanKind;
import org.kobol_lang.observe.SpanStatus;
import org.kobol_lang.observe.Tracer;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.logs.Severity;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.opentelemetry.sdk.logs.SdkLoggerProvider;
import io.opentelemetry.sdk.logs.data.LogRecordData;
import io.opentelemetry.sdk.logs.export.SimpleLogRecordProcessor;
import io.opentelemetry.sdk.metrics.SdkMeterProvider;
import io.opentelemetry.sdk.metrics.data.HistogramPointData;
import io.opentelemetry.sdk.metrics.data.LongPointData;
import io.opentelemetry.sdk.metrics.data.MetricData;
import io.opentelemetry.sdk.metrics.data.MetricDataType;
import io.opentelemetry.sdk.testing.exporter.InMemoryLogRecordExporter;
import io.opentelemetry.sdk.testing.exporter.InMemoryMetricReader;
import io.opentelemetry.sdk.testing.exporter.InMemorySpanExporter;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.data.SpanData;
import io.opentelemetry.sdk.trace.export.SimpleSpanProcessor;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.junit.jupiter.api.Test;

class OtelBridgeTest {
    @Test
    void tracerStampsCorrelationAndSpanKind() {
        Harness harness = new Harness();
        CorrelationId correlationId = CorrelationId.of("corr-1");

        try (Correlation.Scope scope = Correlation.open(correlationId)) {
            assertEquals(correlationId, scope.id());
            Tracer tracer = harness.observe.tracer();
            Span span = tracer.startSpan("charge", SpanKind.CLIENT);
            span.setAttribute("order.id", "42");
            span.setStatus(SpanStatus.OK);
            span.end();
            span.end();
        }

        List<SpanData> spans = harness.spans.getFinishedSpanItems();
        assertEquals(1, spans.size());
        SpanData data = spans.get(0);
        assertEquals("charge", data.getName());
        assertEquals(io.opentelemetry.api.trace.SpanKind.CLIENT, data.getKind());
        assertEquals(StatusCode.OK, data.getStatus().getStatusCode());
        assertEquals(
            "corr-1",
            data.getAttributes().get(AttributeKey.stringKey(OtelTracer.CORRELATION_ATTRIBUTE))
        );
        assertEquals("42", data.getAttributes().get(AttributeKey.stringKey("order.id")));
    }

    @Test
    void spanRecordsExceptionAndStatus() {
        Harness harness = new Harness();
        Span span = harness.observe.tracer().startSpan("boom");
        span.recordException(new IllegalStateException("bad"));
        span.setStatus(SpanStatus.ERROR);
        span.end();

        SpanData data = harness.spans.getFinishedSpanItems().get(0);
        assertEquals(StatusCode.ERROR, data.getStatus().getStatusCode());
        assertTrue(
            data.getEvents().stream().anyMatch(event -> "exception".equals(event.getName()))
        );
    }

    @Test
    void spanRejectsSensitiveAttribute() {
        Harness harness = new Harness();
        Span span = harness.observe.tracer().startSpan("safe");
        try {
            assertThrows(
                IllegalArgumentException.class,
                () -> span.setAttribute("api_key", "secret-value")
            );
        } finally {
            span.end();
        }
    }

    @Test
    void meterRecordsCounterAndHistogram() {
        Harness harness = new Harness();
        Counter counter = harness.observe.meter().counter("orders.created", "Orders created");
        counter.add(3);
        counter.add(2);
        assertThrows(IllegalArgumentException.class, () -> counter.add(-1));

        harness.observe.meter().histogram("order.total", "Order total").record(100);

        Collection<MetricData> metrics = harness.metrics.collectAllMetrics();
        MetricData counterData = metric(metrics, "orders.created");
        assertEquals(MetricDataType.LONG_SUM, counterData.getType());
        long sum = 0L;
        for (LongPointData point : counterData.getLongSumData().getPoints()) {
            sum += point.getValue();
        }
        assertEquals(5L, sum);

        MetricData histogramData = metric(metrics, "order.total");
        assertEquals(MetricDataType.HISTOGRAM, histogramData.getType());
        long count = 0L;
        for (HistogramPointData point : histogramData.getHistogramData().getPoints()) {
            count += point.getCount();
        }
        assertEquals(1L, count);
    }

    @Test
    void auditSinkEmitsLogRecord() {
        Harness harness = new Harness();
        AuditEvent event = AuditEvent.builder("user.login", "alice", AuditOutcome.SUCCESS)
            .at(Instant.parse("2026-12-09T10:15:30Z"))
            .withCorrelation(CorrelationId.of("corr-9"))
            .withAttribute("tenant", "acme")
            .build();

        harness.observe.auditSink().record(event);

        List<LogRecordData> records = harness.logs.getFinishedLogRecordItems();
        assertEquals(1, records.size());
        LogRecordData record = records.get(0);
        assertEquals("user.login", record.getEventName());
        assertEquals("user.login", record.getBodyValue().asString());
        assertEquals(Severity.INFO, record.getSeverity());

        Attributes attributes = record.getAttributes();
        assertEquals(
            "alice",
            attributes.get(AttributeKey.stringKey("kobol.audit.actor"))
        );
        assertEquals(
            "corr-9",
            attributes.get(AttributeKey.stringKey(OtelAuditSink.CORRELATION_ATTRIBUTE))
        );
        assertEquals("acme", attributes.get(AttributeKey.stringKey("tenant")));
    }

    @Test
    void auditOutcomeMapsToSeverity() {
        Harness harness = new Harness();
        AuditSink sink = harness.observe.auditSink();
        sink.record(AuditEvent.of("a", "alice", AuditOutcome.DENIED));
        sink.record(AuditEvent.of("b", "alice", AuditOutcome.FAILURE));

        List<LogRecordData> records = harness.logs.getFinishedLogRecordItems();
        assertEquals(2, records.size());
        assertEquals(Severity.WARN, records.get(0).getSeverity());
        assertEquals(Severity.ERROR, records.get(1).getSeverity());
    }

    @Test
    void noopOpenTelemetryIsSafe() {
        OtelObserve observe = OtelObserve.from(OpenTelemetry.noop(), "noop");
        Span span = observe.tracer().startSpan("work");
        span.end();
        observe.meter().counter("calls", "Calls").add(1);
        observe.auditSink().record(AuditEvent.of("ping", "system", AuditOutcome.SUCCESS));
    }

    private static MetricData metric(Collection<MetricData> metrics, String name) {
        for (MetricData metric : metrics) {
            if (metric.getName().equals(name)) {
                return metric;
            }
        }
        throw new AssertionError("Missing metric: " + name);
    }

    private static final class Harness {
        private final InMemorySpanExporter spans = InMemorySpanExporter.create();
        private final InMemoryMetricReader metrics = InMemoryMetricReader.create();
        private final InMemoryLogRecordExporter logs = InMemoryLogRecordExporter.create();
        private final OtelObserve observe;

        private Harness() {
            SdkTracerProvider tracerProvider = SdkTracerProvider.builder()
                .addSpanProcessor(SimpleSpanProcessor.create(spans))
                .build();
            SdkMeterProvider meterProvider = SdkMeterProvider.builder()
                .registerMetricReader(metrics)
                .build();
            SdkLoggerProvider loggerProvider = SdkLoggerProvider.builder()
                .addLogRecordProcessor(SimpleLogRecordProcessor.create(logs))
                .build();
            OpenTelemetrySdk sdk = OpenTelemetrySdk.builder()
                .setTracerProvider(tracerProvider)
                .setMeterProvider(meterProvider)
                .setLoggerProvider(loggerProvider)
                .build();
            observe = OtelObserve.from(sdk, "kobol-observe-test");
        }
    }
}
