package org.kobol_lang.observe;

/**
 * Thread-scoped correlation id with explicit, nest-safe restoration.
 *
 * <p>Open a scope around one unit of work and close it in a {@code finally}
 * block. Closing restores the previous id on the same thread, or clears the
 * thread binding when there was none. The scope is idempotent.
 *
 * <p>This holder is thread-confined. Propagate {@link CorrelationId} explicitly
 * to another thread; do not expect the binding to cross threads.
 */
public final class Correlation {
    private static final ThreadLocal<CorrelationId> CURRENT =
        new ThreadLocal<CorrelationId>();

    private Correlation() {
    }

    /** Current id, or {@code null} when this thread has no scope. */
    public static CorrelationId current() {
        return CURRENT.get();
    }

    /** Opens a scope with a required id. */
    public static Scope open(CorrelationId id) {
        return openValue(Observe.nonNull(id, "Correlation id"));
    }

    /** Opens a scope with a fresh random id. */
    public static Scope openRandom() {
        return open(CorrelationId.random());
    }

    private static Scope openValue(CorrelationId id) {
        CorrelationId previous = CURRENT.get();
        CURRENT.set(id);
        return new Scope(previous, id);
    }

    /** Restores the previous thread binding when closed. */
    public static final class Scope implements AutoCloseable {
        private final CorrelationId previous;
        private final CorrelationId id;
        private boolean closed;

        private Scope(CorrelationId previous, CorrelationId id) {
            this.previous = previous;
            this.id = id;
        }

        public CorrelationId id() {
            return id;
        }

        @Override
        public void close() {
            if (closed) {
                return;
            }
            closed = true;
            if (previous == null) {
                CURRENT.remove();
            } else {
                CURRENT.set(previous);
            }
        }
    }
}
