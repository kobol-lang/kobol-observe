package org.kobol_lang.observe;

/** Health of one component or dependency. */
public enum HealthStatus {
    /** The component is fully available. */
    UP,
    /** The component works with reduced capacity or a degraded dependency. */
    DEGRADED,
    /** The component state could not be determined. */
    UNKNOWN,
    /** The component is unavailable. */
    DOWN;

    int weight() {
        switch (this) {
            case DOWN:
                return 3;
            case DEGRADED:
                return 2;
            case UNKNOWN:
                return 1;
            case UP:
                return 0;
            default:
                return 0;
        }
    }
}
