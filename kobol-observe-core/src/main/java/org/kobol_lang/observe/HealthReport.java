package org.kobol_lang.observe;

import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

/** Immutable health snapshot with a computed overall status. */
public final class HealthReport {
    private final HealthStatus status;
    private final Map<String, HealthCheckResult> results;

    public HealthReport(Map<String, HealthCheckResult> results) {
        TreeMap<String, HealthCheckResult> copy = new TreeMap<String, HealthCheckResult>();
        if (results != null) {
            for (Map.Entry<String, HealthCheckResult> entry : results.entrySet()) {
                copy.put(
                    Observe.text(entry.getKey(), "Health check name"),
                    Observe.nonNull(entry.getValue(), "Health check result")
                );
            }
        }
        HealthStatus worst = HealthStatus.UP;
        for (HealthCheckResult result : copy.values()) {
            if (result.status().weight() > worst.weight()) {
                worst = result.status();
            }
        }
        this.status = worst;
        this.results = Collections.unmodifiableMap(copy);
    }

    /** Worst status across every probe. */
    public HealthStatus status() {
        return status;
    }

    /** Probe results keyed by check name, in name order. */
    public Map<String, HealthCheckResult> results() {
        return results;
    }

    /** True only when every probe reports {@link HealthStatus#UP}. */
    public boolean isHealthy() {
        return status == HealthStatus.UP;
    }
}
