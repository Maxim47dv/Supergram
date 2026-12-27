package org.telegram.messenger;

/** Pure policy model: explicit per-device opt-in, and only for new auto-downloads. */
public final class SupergramMediaPolicy {
    public static final int METERED = 1, POWER_SAVE = 2, STORAGE_LOW = 4;
    private static final int ALL = METERED | POWER_SAVE | STORAGE_LOW;

    private SupergramMediaPolicy() {}

    public static boolean validFlag(int flag) {
        return flag == METERED || flag == POWER_SAVE || flag == STORAGE_LOW;
    }
    public static int with(int mask, int flag, boolean enabled) {
        if (!validFlag(flag)) throw new IllegalArgumentException("Unknown media guard");
        return (enabled ? mask | flag : mask & ~flag) & ALL;
    }
    static boolean blocks(int enabled, int active) {
        return (enabled & active & ALL) != 0;
    }
    // A Telegram preset change must always be applied. Clearing the last temporary
    // condition additionally reconsiders any queued work; entering pause never cancels
    // an active, potentially user-requested FileLoader operation.
    static boolean reconsider(int before, int after, boolean wasPaused, boolean nowPaused) {
        return before != after || (wasPaused && !nowPaused);
    }
}
