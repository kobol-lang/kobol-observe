package org.kobol_lang.observe;

import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ConcurrentSkipListMap;

/**
 * Thread-safe collection of named health probes.
 *
 * <p>A probe that throws is reported as {@link HealthStatus#DOWN} with the
 * exception class name. The exception message is not copied into the report,
 * because it may carry a secret.
 */
public final class HealthRegistry {
    private final ConcurrentMap<String, HealthCheck> checks =
        new ConcurrentSkipListMap<String, HealthCheck>();

    /** Adds a probe. Returns this registry for chaining. */
    public HealthRegistry register(HealthCheck check) {
        HealthCheck required = Observe.nonNull(check, "Health check");
        String name = Observe.text(required.name(), "Health check name");
        HealthCheck existing = checks.putIfAbsent(name, required);
        if (existing != null) {
            throw new IllegalArgumentException("Duplicate health check: " + name);
        }
        return this;
    }

    /** Runs every probe and returns a deterministic snapshot. */
    public HealthReport report() {
        TreeMap<String, HealthCheckResult> results = new TreeMap<String, HealthCheckResult>();
        for (Map.Entry<String, HealthCheck> entry : checks.entrySet()) {
            results.put(entry.getKey(), run(entry.getValue()));
        }
        return new HealthReport(results);
    }

    private static HealthCheckResult run(HealthCheck check) {
        try {
            HealthCheckResult result = check.check();
            if (result == null) {
                return HealthCheckResult.of(
                    HealthStatus.UNKNOWN,
                    "Health check returned null"
                );
            }
            return result;
        } catch (RuntimeException failure) {
            return HealthCheckResult.of(
                HealthStatus.DOWN,
                failure.getClass().getName()
            );
        }
    }
}
