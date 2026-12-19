# kobol-observe

Vendor-neutral observability contracts and an optional OpenTelemetry bridge for Kobol projects. No Spring, no CDI, and no container.

This repository owns the first slice of the P2 operations capability. It publishes a Java 8 contract module and a Java 8 OpenTelemetry API bridge. Callers get correlation, spans, counters, histograms, health, and audit through narrow ports; only the bridge imports OpenTelemetry.

## Strategy

One correlation id per logical operation. Vendor types stay outside every contract. Telemetry carries names and outcomes, never passwords, tokens, cookies, or authorization values.

| Module | JVM floor | Job |
| --- | ---: | --- |
| `kobol-observe-core` | Java 8 | Correlation, span, counter, histogram, health, audit, and diagnostic contracts |
| `kobol-observe-otel` | Java 8 | OpenTelemetry API bridge for trace, metric, and audit signals |

`kobol-observe-core` has no external runtime dependency and references no OpenTelemetry type. OpenTelemetry types stay inside `kobol-observe-otel`.

## Module rules

1. `kobol-observe-core` stays Java 8 bytecode and must have an empty external runtime dependency set.
2. `kobol-observe-core` must not reference `io.opentelemetry` bytecode.
3. `kobol-observe-otel` ships Java 8 bytecode and resolves only the OpenTelemetry API at runtime. It must not ship the SDK or an exporter.
4. A public bridge constructor may accept an OpenTelemetry API type; that is the one adapter boundary.
5. Telemetry attribute keys must not name a secret. `TelemetryKeys` fails fast on passwords, tokens, cookies, credentials, and authorization values.
6. A health check that throws is reported as `DOWN` with the exception class name, not its message.
7. Health results and audit attributes are immutable and sorted, so a report is deterministic.
8. Correlation is thread-confined. Propagate the id explicitly to another thread.

## Compatibility rule

Use the latest artifact that still supports the target JVM.

| Artifact | Version | Why |
| --- | ---: | --- |
| OpenTelemetry BOM | `1.68.0` | Current stable line; API jar ships Java 8 bytecode |
| JUnit | `5.14.5` | Last JUnit line that runs on the Java 8 gate |
| Gradle | `9.5.1` | Build tooling on JDK 21 |

Pins live in `gradle/libs.versions.toml`. Both modules compile with `options.release.set(8)`. The test matrix runs on 8, 17, and 21.

## Build

```powershell
.\gradlew.bat clean build verifyBytecode --console=plain
```

## Maven Central

Published coordinates use `org.kobol-lang.observe`, for example
`org.kobol-lang.observe:kobol-observe-core`.
Release tags run `.github/workflows/publish-central.yml`.
The namespace, signing key, and Portal token must be configured before the first release.

`verifyBytecode` runs five gates:

1. class major version at or below 52 for both modules;
2. jar entries free of Spring, Kotlin, `ru.nsk`, and `module-info.class`;
3. runtime dependencies free of Spring, Kotlin, and `ru.nsk`;
4. `kobol-observe-core` has no external runtime dependency and no OpenTelemetry reference;
5. `kobol-observe-otel` resolves exactly one `opentelemetry-api` at `1.68.0`, ships no SDK or exporter, and has no cross-capability dependency.

`verifyObserveBoundary` asserts core jar major 52, adapter jar major 52, no `io/opentelemetry` string in the core jar, and a core dependency from the adapter.

Publish every module to the local Maven cache:

```powershell
.\gradlew.bat publishToMavenLocal
```

## Correlation

```java
try (Correlation.Scope scope = Correlation.open(CorrelationId.random())) {
    String id = scope.id().value();
    // one logical unit of work
}
```

`Correlation.current()` returns the active id or `null`. `open` restores the previous id when the scope closes, so nested scopes are safe. The binding is a `ThreadLocal`; pass the id in a task or message to reach another thread.

## Trace

```java
Span span = tracer.startSpan("orders.create", SpanKind.SERVER);
try {
    span.setAttribute("order.id", "42");
    // work
    span.setStatus(SpanStatus.OK);
} catch (RuntimeException failure) {
    span.recordException(failure);
    span.setStatus(SpanStatus.ERROR);
    throw failure;
} finally {
    span.end();
}
```

`SpanKind` maps to the OpenTelemetry span kind. `SpanStatus` maps to `UNSET`, `OK`, or `ERROR`. `end()` is idempotent.

## Metric

```java
Counter orders = meter.counter("orders.created", "Orders created");
orders.add(1);

Histogram total = meter.histogram("order.total", "Order total");
total.record(120);
```

A counter rejects a negative delta. A histogram accepts any observed long.

## Health

```java
HealthRegistry registry = new HealthRegistry()
    .register(HealthCheck.of("database", () -> HealthCheckResult.up()))
    .register(HealthCheck.of("cache", () -> HealthCheckResult.degraded("warm")));

HealthReport report = registry.report();
if (!report.isHealthy()) {
    // report.status() is the worst status across every probe
}
```

The overall status is the worst probe status: `DOWN` beats `DEGRADED`, which beats `UNKNOWN`, which beats `UP`. A throwing probe becomes `DOWN` with its exception class name. Duplicate names are rejected.

## Audit

```java
AuditEvent event = AuditEvent.builder("user.login", "alice", AuditOutcome.SUCCESS)
    .withCorrelation(Correlation.current())
    .withAttribute("tenant", "acme")
    .build();

auditSink.record(event);
```

`AuditEvent` copies its attributes in key order and rejects a sensitive key. `AuditOutcome` is `SUCCESS`, `DENIED`, or `FAILURE`.

## OpenTelemetry bridge

```java
OtelObserve observe = OtelObserve.from(openTelemetry, "orders-service");

Tracer tracer = observe.tracer();
Meter meter = observe.meter();
AuditSink auditSink = observe.auditSink();
```

The bridge maps:

| Contract | OpenTelemetry signal |
| --- | --- |
| `Tracer` and `Span` | Trace API |
| `Counter` and `Histogram` | Metrics API |
| `AuditSink` | Logs bridge |

Every new span carries `kobol.correlation_id` from the active `Correlation` scope. Audit records map `SUCCESS` to `INFO`, `DENIED` to `WARN`, and `FAILURE` to `ERROR`, and carry `kobol.correlation_id` when present.

All three bridges share one instrumentation scope name. Use `OtelTracer.from`, `OtelMeter.from`, and `OtelAuditSink.from` when you need only one signal.

## Sensitive values

`TelemetryKeys` rejects an attribute key that contains a password, token, cookie, credential, authorization, or private-key marker. The guard is conservative on purpose. Rename a benign key rather than weaken it, because a trace or audit trail that carries a secret is a breach with a longer retention window.

The guard checks key names, not values. Do not put a secret in a value under an innocent key.

## Failure behavior

```java
ObserveException failure = ObserveException.of(
    ObserveCodes.AUDIT_SINK_FAILED,
    ObserveErrorCategory.RUNTIME,
    "Audit sink failed",
    "Retry the action",
    cause
);
```

Every failure carries a stable code, a category, a message, and one remediation hint. `ObserveCodes` defines `INVALID_ARGUMENT`, `HEALTH_CHECK_FAILED`, and `AUDIT_SINK_FAILED`.

## Acceptance evidence

| Acceptance | Evidence |
| --- | --- |
| Correlation id reaches the trace | `OtelBridgeTest.tracerStampsCorrelationAndSpanKind` asserts `kobol.correlation_id` on the exported span |
| Nested correlation scopes restore the previous id | `ObserveContractsTest.correlationScopeRestoresPrevious` |
| Span kind, status, and exceptions are exported | `OtelBridgeTest.tracerStampsCorrelationAndSpanKind`, `spanRecordsExceptionAndStatus` |
| Counters and histograms aggregate | `OtelBridgeTest.meterRecordsCounterAndHistogram` |
| Health aggregation is deterministic and fail-safe | `ObserveContractsTest.healthReportUsesWorstStatus`, `healthRegistryRunsChecksAndCatchesFailure` |
| Audit records map outcomes and correlation | `OtelBridgeTest.auditSinkEmitsLogRecord`, `auditOutcomeMapsToSeverity` |
| Secrets are rejected at the attribute boundary | `ObserveContractsTest.telemetryKeysFlagSensitiveNames`, `OtelBridgeTest.spanRejectsSensitiveAttribute` |
| No-op ports are safe defaults | `ObserveContractsTest.noopPortsValidateAndDiscard`, `OtelBridgeTest.noopOpenTelemetryIsSafe` |
| Core stays vendor-neutral and Java 8 | `verifyObserveBoundary`, `verifyDependencies`, `verifyBytecode` |

## Scope

Implemented:

- immutable correlation id with nest-safe thread scope;
- vendor-neutral span, tracer, counter, histogram, meter, health, and audit ports;
- deterministic health aggregation with fail-safe probe handling;
- immutable audit events with sensitive-key rejection;
- OpenTelemetry API bridge for trace, metric, and audit signals;
- bytecode, jar content, dependency, and observe boundary gates;
- test matrix on Java 8, 17, and 21.

Deferred:

- metrics export and sampler configuration;
- trace context propagation across process boundaries;
- OpenTelemetry SDK and exporter lifecycle;
- API security, resilience, and OpenAPI modules from P2;
- a production telemetry backend and retention policy;
- Git remote, tags, and release publication.
