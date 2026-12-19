package org.kobol_lang.observe;

/** Immutable result of one health probe. */
public final class HealthCheckResult {
    private final HealthStatus status;
    private final String message;

    private HealthCheckResult(HealthStatus status, String message) {
        this.status = status;
        this.message = message;
    }

    public static HealthCheckResult up() {
        return new HealthCheckResult(HealthStatus.UP, "");
    }

    public static HealthCheckResult degraded(String message) {
        return of(HealthStatus.DEGRADED, message);
    }

    public static HealthCheckResult down(String message) {
        return of(HealthStatus.DOWN, message);
    }

    public static HealthCheckResult of(HealthStatus status, String message) {
        HealthStatus checkedStatus = Observe.nonNull(status, "Health status");
        return new HealthCheckResult(checkedStatus, message == null ? "" : message);
    }

    public HealthStatus status() {
        return status;
    }

    public String message() {
        return message;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof HealthCheckResult)) {
            return false;
        }
        HealthCheckResult that = (HealthCheckResult) other;
        return status == that.status && message.equals(that.message);
    }

    @Override
    public int hashCode() {
        return 31 * status.hashCode() + message.hashCode();
    }

    @Override
    public String toString() {
        return message.isEmpty() ? status.name() : status.name() + ": " + message;
    }
}
