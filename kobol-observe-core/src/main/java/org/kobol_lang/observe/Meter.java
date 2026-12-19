package org.kobol_lang.observe;

/** Vendor-neutral instrument factory. */
public interface Meter {
    /** Creates a monotonic counter. */
    Counter counter(String name, String description);

    /** Creates a value-distribution histogram. */
    Histogram histogram(String name, String description);

    /** Returns a meter that records nothing. */
    static Meter noop() {
        return NoopMeter.INSTANCE;
    }
}
