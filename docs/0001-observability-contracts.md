# Observability contracts and OpenTelemetry bridge (P2 slice)

Status: implemented
Scope: `kobol-observe-core` (Java 8) and `kobol-observe-otel` (Java 8) over the OpenTelemetry API 1.68.0

## Problem

Telemetry added one call at a time produces five problems:

- every module chooses its own tracing or metrics library;
- a correlation id lives in one logger and disappears at the next boundary;
- an exception message can carry a password into a trace, metric, or audit log;
- a health endpoint reports `UP` because one probe threw and nobody caught it;
- an audit trail records the action but not who did it or which request caused it.

The contracts must make each choice explicit without leaking OpenTelemetry into
the core module or forcing the SDK onto an application that only needs the API.

## Containment

- Contract types stay vendor-neutral in `kobol-observe-core`.
- OpenTelemetry types stay inside `kobol-observe-otel`.
- The core module compiles for Java 8 and has no external runtime dependency.
- The adapter compiles for Java 8 and publishes the OpenTelemetry API at compile
  scope because its public constructors accept OpenTelemetry types.
- The adapter never ships the OpenTelemetry SDK or an exporter.
- Correlation is a thread-confined scope with explicit propagation.
- Health and audit normalization live in the core, not the bridge.

## Root cause

A logger, a tracer, and a meter are separate extension points with separate
lifecycles. Without one correlation owner, every boundary invents a request id.
Without a shared attribute rule, a secret reaches an exporter that keeps data
longer than the application log. Without a report owner, a health endpoint
summarizes probes it never ran. A vendor type in a core signature then couples
every consumer to that vendor.

## Corrective choice

### Contract boundary

`kobol-observe-core` publishes:

- `CorrelationId` and `Correlation`: one id, one nest-safe thread scope;
- `Span`, `SpanKind`, `SpanStatus`, and `Tracer`: one timed unit of work;
- `Counter`, `Histogram`, and `Meter`: two narrow metric instruments;
- `HealthStatus`, `HealthCheck`, `HealthCheckResult`, `HealthReport`, and
  `HealthRegistry`: deterministic health aggregation;
- `AuditOutcome`, `AuditEvent`, and `AuditSink`: an immutable security record;
- `TelemetryKeys`: the sensitive-key guard;
- `ObserveErrorCategory`, `ObserveCodes`, and `ObserveException`: named
  failures.

No type in this list references OpenTelemetry.

### Correlation

`CorrelationId` accepts a non-blank, whitespace-free token up to 128 characters.
That fits a log field and prevents header injection. `Correlation.random()`
supplies a UUID when no upstream id exists.

`Correlation.open` stores the previous id and restores it on close, so nested
scopes are safe. The scope is idempotent. The holder is a `ThreadLocal`; a
thread pool or reactive boundary must propagate the id explicitly.

### Trace

`Tracer.startSpan` takes a name and a `SpanKind`. `Span` exposes one string
attribute, a status, an exception, a named event, and `end`. The narrow surface
is deliberate: an adapter does not mirror the complete vendor API.

The no-op tracer validates its input, so a misuse fails in tests even when no
bridge is wired. `end` is idempotent in both the no-op and the adapter.

### Metric

`Counter.add` rejects a negative delta. `Histogram.record` accepts any observed
long. Two instruments cover the common operational questions: how many, and how
large. Gauges, observable callbacks, and exemplars stay out until a workload
needs them.

### Health

`HealthRegistry` runs every probe, catches a runtime failure, and records
`DOWN` with the exception class name. The exception message is never copied,
because it may carry a secret.

`HealthReport` computes the worst status: `DOWN` beats `DEGRADED`, which beats
`UNKNOWN`, which beats `UP`. Results are sorted by check name, so two reports
over the same state render the same way. An empty registry is `UP`.

A probe may block. The registry does not impose a timeout; the probe owns one.

### Audit

`AuditEvent` carries an action, an actor, an outcome, an instant, an optional
correlation id, and immutable attributes. Attributes are copied into a sorted
map and exposed read-only. A key that names a password, token, cookie,
credential, authorization value, or private key is rejected.

The guard checks keys, not values. A secret under an innocent key still leaks;
call-site review remains necessary.

### Sensitive-value guard

`TelemetryKeys.isSensitive` checks a conservative marker list.
`requireSafe` throws on a match. The core no-op span, the core audit event, and
the OpenTelemetry span all call it. The guard fails at the attribute boundary,
before an exporter can retain the value.

### OpenTelemetry bridge

`OtelObserve.from` builds three bridges under one instrumentation scope:

- `OtelTracer` maps `SpanKind` and `SpanStatus`, and stamps
  `kobol.correlation_id` from the active scope;
- `OtelMeter` maps counters and histograms to the long instruments;
- `OtelAuditSink` maps audit outcomes to `INFO`, `WARN`, and `ERROR`, and
  carries the correlation id when present.

The API is enough for this bridge. The SDK and exporter lifecycle belongs to the
application, so the adapter stays small and the dependency gate keeps the SDK
off its runtime classpath.

### Dependency and bytecode gates

- `kobol-observe-core` has an empty external runtime dependency set and no
  `io/opentelemetry` string in its jar.
- `kobol-observe-otel` resolves exactly one `opentelemetry-api` at `1.68.0`,
  ships no SDK or exporter, and pulls no cross-capability dependency.
- Both jars carry major 52.
- Neither jar carries Spring, Kotlin, `ru.nsk`, or `module-info.class`.

## Rejected alternatives

- **Let every module pick its own tracing library.** Rejected: correlation and
  attribute policy diverge at the first boundary.
- **Put OpenTelemetry types in the core contract.** Rejected: it forces every
  consumer onto the API and breaks the vendor-neutral rule.
- **Ship the SDK from the adapter.** Rejected: it picks an exporter and a
  lifecycle for the application, and adds the SDK to every runtime graph.
- **Buffer audit events when no log SDK is installed.** Rejected: an unbounded
  in-memory buffer is a leak and a shutdown hazard. Drop the record and let the
  application install a log SDK.
- **Treat a thrown health probe as `UP`.** Rejected: it hides an unknown state
  behind a green endpoint.
- **Leave correlation to the logger MDC.** Rejected: MDC does not cross a span or
  a message, and it is not portable across runtimes.
- **Redact values inside the bridge.** Rejected as a security claim: redaction
  by pattern is incomplete. Reject a sensitive key early and review call sites.

## Consequences

- A caller gets correlation, spans, metrics, health, and audit without importing
  OpenTelemetry.
- A call site that uses the core ports can swap the bridge without changing the
  business code.
- The adapter is Java 8 and adds only the OpenTelemetry API to a runtime graph.
- An application that needs export must add the SDK and an exporter itself.
- Audit records are dropped when no log SDK is installed.
- Correlation stays thread-confined; executors and reactive chains need explicit
  propagation.
- Health is an in-process view, not a cluster-wide probe.

## Acceptance evidence

| Acceptance | Test |
| --- | --- |
| Correlation reaches the span | `OtelBridgeTest.tracerStampsCorrelationAndSpanKind` |
| Nested scopes restore the previous id | `ObserveContractsTest.correlationScopeRestoresPrevious` |
| Span status and exceptions are exported | `OtelBridgeTest.spanRecordsExceptionAndStatus` |
| Counter and histogram aggregate | `OtelBridgeTest.meterRecordsCounterAndHistogram` |
| Health aggregation is deterministic | `ObserveContractsTest.healthReportUsesWorstStatus` |
| A throwing probe fails safe | `ObserveContractsTest.healthRegistryRunsChecksAndCatchesFailure` |
| Audit outcome and correlation are exported | `OtelBridgeTest.auditSinkEmitsLogRecord` |
| Severity follows the outcome | `OtelBridgeTest.auditOutcomeMapsToSeverity` |
| Secrets are rejected | `ObserveContractsTest.telemetryKeysFlagSensitiveNames`, `OtelBridgeTest.spanRejectsSensitiveAttribute` |
| Core stays vendor-neutral and Java 8 | `verifyObserveBoundary`, `verifyDependencies`, `verifyBytecode` |
