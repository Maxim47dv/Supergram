package org.telegram.messenger;

import java.util.Random;

/** A three-beacon Lights Out puzzle. State exists only while the puzzle is open. */
public final class SupergramConstellation {
    // Pressing a beacon toggles that beacon and its immediate neighbours.
    private static final int[] MASKS = {3, 7, 6};
    private int bits;
    private int turns;

    public SupergramConstellation(int initial) {
        if (initial < 0 || initial >= 7) throw new IllegalArgumentException("Unsolved state required");
        bits = initial;
    }

    public static SupergramConstellation start(Random random) {
        return new SupergramConstellation(random.nextInt(7));
    }

    private static void requireBeacon(int i) {
        if (i < 0 || i > 2) throw new IllegalArgumentException("Unknown beacon");
    }

    public boolean lit(int i) {
        requireBeacon(i);
        return (bits & (1 << i)) != 0;
    }

    public boolean solved() { return bits == 7; }
    public int turns() { return turns; }

    public void press(int i) {
        requireBeacon(i);
        if (!solved()) {
            bits ^= MASKS[i];
            turns++;
        }
    }

    /** Return a move on the shortest route, with no side effects. */
    public int hint() {
        if (solved()) return -1;
        // These three masks are independent, so each state has exactly one solution
        // subset. Presses commute and pressing twice cancels.
        for (int subset = 1; subset < 8; subset++) {
            int next = bits;
            for (int i = 0; i < 3; i++)
                if ((subset & (1 << i)) != 0) next ^= MASKS[i];
            if (next == 7) return Integer.numberOfTrailingZeros(subset);
        }
        throw new IllegalStateException("Unreachable board");
    }
}
