package org.kobol_lang.observe;

import java.util.function.Supplier;

/** One named health probe. */
public interface HealthCheck {
    /** Stable, unique name used in the report. */
    String name();

    /** Runs the probe and returns its current result. */
    HealthCheckResult check();

    /** Builds a probe from a name and a supplier. */
    static HealthCheck of(String name, Supplier<HealthCheckResult> probe) {
        final String checkName = Observe.text(name, "Health check name");
        final Supplier<HealthCheckResult> checkProbe = Observe.nonNull(probe, "Health probe");
        return new HealthCheck() {
            @Override
            public String name() {
                return checkName;
            }

            @Override
            public HealthCheckResult check() {
                return checkProbe.get();
            }
        };
    }
}
