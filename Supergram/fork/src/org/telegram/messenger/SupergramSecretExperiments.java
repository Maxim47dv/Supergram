package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;

/** Opt-in, local-only flags. No experiment modifies either of the user's saved lists. */
public final class SupergramSecretExperiments {
    public static final int TODO_FIRST = 1, ALPHABETIC_PHRASES = 2;

    private SupergramSecretExperiments() {}

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(
                "supergram_experiments_v1", Context.MODE_PRIVATE);
    }

    private static String key(int flag) {
        switch (flag) {
            case TODO_FIRST: return "todo_first";
            case ALPHABETIC_PHRASES: return "alphabetic_phrases";
            default: throw new IllegalArgumentException("Unknown experiment");
        }
    }

    public static boolean isEnabled(int flag) { return prefs().getBoolean(key(flag), false); }

    public static void setEnabled(int flag, boolean value) {
        prefs().edit().putBoolean(key(flag), value).apply();
    }
}
