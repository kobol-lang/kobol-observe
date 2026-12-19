package org.kobol_lang.observe;

/** Distribution of observed values. */
public interface Histogram {
    /** Records one value. */
    void record(long value);
}
