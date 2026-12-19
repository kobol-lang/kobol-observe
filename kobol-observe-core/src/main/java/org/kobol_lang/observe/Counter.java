package org.kobol_lang.observe;

/** Monotonic counter. */
public interface Counter {
    /** Adds a non-negative delta. */
    void add(long value);
}
