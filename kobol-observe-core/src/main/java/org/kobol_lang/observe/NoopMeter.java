package org.kobol_lang.observe;

/** Meter that validates its input and records nothing. */
final class NoopMeter implements Meter {
    static final Meter INSTANCE = new NoopMeter();

    private NoopMeter() {
    }

    @Override
    public Counter counter(String name, String description) {
        Observe.text(name, "Counter name");
        Observe.text(description, "Counter description");
        return NoopCounter.INSTANCE;
    }

    @Override
    public Histogram histogram(String name, String description) {
        Observe.text(name, "Histogram name");
        Observe.text(description, "Histogram description");
        return NoopHistogram.INSTANCE;
    }

    private static final class NoopCounter implements Counter {
        private static final Counter INSTANCE = new NoopCounter();

        private NoopCounter() {
        }

        @Override
        public void add(long value) {
            if (value < 0L) {
                throw new IllegalArgumentException("Counter delta must be non-negative");
            }
        }
    }

    private static final class NoopHistogram implements Histogram {
        private static final Histogram INSTANCE = new NoopHistogram();

        private NoopHistogram() {
        }

        @Override
        public void record(long value) {
            // Any observed value is valid.
        }
    }
}
