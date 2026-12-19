package org.kobol_lang.observe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ObserveContractsTest {
    @Test
    void correlationIdRejectsBlank() {
        assertThrows(IllegalArgumentException.class, () -> CorrelationId.of("  "));
    }

    @Test
    void correlationIdRejectsWhitespace() {
        assertThrows(IllegalArgumentException.class, () -> CorrelationId.of("a b"));
    }

    @Test
    void correlationIdRejectsTooLong() {
        String tooLong = repeat('x', 129);
        assertThrows(IllegalArgumentException.class, () -> CorrelationId.of(tooLong));
    }

    @Test
    void correlationScopeRestoresPrevious() {
        assertNull(Correlation.current());
        CorrelationId first = CorrelationId.of("first");
        CorrelationId second = CorrelationId.of("second");

        try (Correlation.Scope outer = Correlation.open(first)) {
            assertEquals(first, outer.id());
            assertEquals(first, Correlation.current());
            try (Correlation.Scope inner = Correlation.open(second)) {
                assertEquals(second, inner.id());
                assertEquals(second, Correlation.current());
            }
            assertEquals(first, Correlation.current());
        }

        assertNull(Correlation.current());
    }

    @Test
    void healthReportUsesWorstStatus() {
        Map<String, HealthCheckResult> results = new LinkedHashMap<String, HealthCheckResult>();
        results.put("b", HealthCheckResult.up());
        results.put("a", HealthCheckResult.degraded("slow"));

        HealthReport report = new HealthReport(results);

        assertEquals(HealthStatus.DEGRADED, report.status());
        assertFalse(report.isHealthy());
        assertEquals("[a, b]", report.results().keySet().toString());
        assertThrows(
            UnsupportedOperationException.class,
            () -> report.results().put("c", HealthCheckResult.up())
        );
    }

    @Test
    void healthRegistryRunsChecksAndCatchesFailure() {
        HealthRegistry registry = new HealthRegistry()
            .register(check("db", HealthCheckResult.up()))
            .register(check("cache", HealthCheckResult.degraded("warm")))
            .register(failing("boom"));

        HealthReport report = registry.report();

        assertEquals(HealthStatus.DOWN, report.status());
        assertEquals("[boom, cache, db]", report.results().keySet().toString());
        assertEquals(
            "java.lang.IllegalStateException",
            report.results().get("boom").message()
        );
    }

    @Test
    void healthRegistryReportsEmptyRegistryAsUp() {
        HealthReport report = new HealthRegistry().report();

        assertEquals(HealthStatus.UP, report.status());
        assertTrue(report.isHealthy());
        assertTrue(report.results().isEmpty());
    }

    @Test
    void healthRegistryRejectsDuplicateName() {
        HealthRegistry registry = new HealthRegistry()
            .register(check("db", HealthCheckResult.up()));

        assertThrows(
            IllegalArgumentException.class,
            () -> registry.register(check("db", HealthCheckResult.up()))
        );
    }

    @Test
    void auditEventSortsAttributesAndRejectsSensitiveKey() {
        AuditEvent event = AuditEvent.of("user.login", "alice", AuditOutcome.SUCCESS)
            .withAttribute("tenant", "acme")
            .withAttribute("region", "eu");

        assertEquals("[region, tenant]", event.attributes().keySet().toString());
        assertThrows(
            IllegalArgumentException.class,
            () -> event.withAttribute("api_key", "secret-value")
        );
    }

    @Test
    void auditEventCopiesAreImmutable() {
        AuditEvent base = AuditEvent.of("user.login", "alice", AuditOutcome.SUCCESS);
        AuditEvent enriched = base.withAttribute("tenant", "acme");

        assertTrue(base.attributes().isEmpty());
        assertEquals("acme", enriched.attributes().get("tenant"));
        assertThrows(
            UnsupportedOperationException.class,
            () -> enriched.attributes().put("region", "eu")
        );
    }

    @Test
    void auditEventBuilderCarriesCorrelation() {
        CorrelationId correlationId = CorrelationId.of("corr-1");

        AuditEvent event = AuditEvent.builder("order.cancel", "alice", AuditOutcome.DENIED)
            .withCorrelation(correlationId)
            .withAttribute("order", "42")
            .build();

        assertEquals(correlationId, event.correlationId());
        assertEquals(AuditOutcome.DENIED, event.outcome());
        assertEquals("42", event.attributes().get("order"));
    }

    @Test
    void telemetryKeysFlagSensitiveNames() {
        assertTrue(TelemetryKeys.isSensitive("user.password"));
        assertTrue(TelemetryKeys.isSensitive("HTTP_AUTHORIZATION"));
        assertFalse(TelemetryKeys.isSensitive("order.total"));
        assertThrows(IllegalArgumentException.class, () -> TelemetryKeys.requireSafe("bearer"));
    }

    @Test
    void noopPortsValidateAndDiscard() {
        Span span = Tracer.noop().startSpan("work", SpanKind.INTERNAL);
        span.setAttribute("order.id", "42");
        span.setStatus(SpanStatus.OK);
        span.addEvent("checked");
        span.end();
        span.end();

        Counter counter = Meter.noop().counter("orders.created", "Orders created");
        counter.add(1);
        assertThrows(IllegalArgumentException.class, () -> counter.add(-1));
        Meter.noop().histogram("order.total", "Order total").record(100);

        AuditSink.noop().record(
            AuditEvent.of("user.login", "alice", AuditOutcome.SUCCESS)
        );
    }

    @Test
    void observeExceptionCarriesDiagnostics() {
        ObserveException failure = ObserveException.of(
            ObserveCodes.AUDIT_SINK_FAILED,
            ObserveErrorCategory.RUNTIME,
            "Audit sink failed",
            "Retry the action"
        );

        assertEquals(ObserveCodes.AUDIT_SINK_FAILED, failure.getCode());
        assertEquals(ObserveErrorCategory.RUNTIME, failure.getCategory());
        assertEquals("Retry the action", failure.getRemediation());
    }

    private static HealthCheck check(String name, HealthCheckResult result) {
        return HealthCheck.of(name, () -> result);
    }

    private static HealthCheck failing(String name) {
        return new HealthCheck() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public HealthCheckResult check() {
                throw new IllegalStateException("secret=abc");
            }
        };
    }

    private static String repeat(char value, int count) {
        StringBuilder builder = new StringBuilder(count);
        for (int index = 0; index < count; index++) {
            builder.append(value);
        }
        return builder.toString();
    }
}
