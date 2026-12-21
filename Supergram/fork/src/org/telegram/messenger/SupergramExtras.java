package org.telegram.messenger;

import android.content.SharedPreferences;

/** Local preferences shared by the translator and the settings screen. */
public final class SupergramExtras {
    private SupergramExtras() {}
    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("supergram_extra", 0);
    }
    public static boolean option(String key, boolean fallback) {
        return prefs().getBoolean(key, fallback);
    }
    public static void toggle(String key, boolean fallback) {
        prefs().edit().putBoolean(key, !option(key, fallback)).apply();
    }
    public static String language() {
        return prefs().getString("translation_language", "ru");
    }
    public static void language(String value) {
        prefs().edit().putString("translation_language", value).apply();
    }
    public static void toggleAnimations() {
        SharedConfig.setAnimationsEnabled(!SharedConfig.animationsEnabled());
        MessagesController.getGlobalMainSettings().edit()
                .putBoolean("view_animations", SharedConfig.animationsEnabled()).apply();
    }
}
