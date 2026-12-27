package org.telegram.messenger;

/** Per-view sequence; takes monotonic click times, never stores interaction history. */
public final class SupergramTapGate {
    public static final int TAPS = 10;
    public static final int GEAR_GAP_MS = 350;
    public static final int HEADER_GAP_MS = 850;
    private final int gap;
    private int count;
    private long last;

    public SupergramTapGate(int gap) {
        if (gap <= 0) throw new IllegalArgumentException("Positive gap required");
        this.gap = gap;
    }

    /** Returns true exactly once on the tenth tap, and then resets. */
    public boolean tap(long now) {
        if (count != 0 && (now < last || now - last > gap)) reset();
        last = now;
        if (++count < TAPS) return false;
        reset();
        return true;
    }

    public void reset() { last = 0; count = 0; }
}
