package org.telegram.messenger;

/** Common presentation values, independent of Android so accessibility can be tested on the JVM. */
public final class SupergramStyle {
    private SupergramStyle() {}

    public static final int FILL = 0xFF0067D9;
    public static final int BADGE = 0xFFCC2436;
    public static final int LIGHT_SECONDARY = 0xFF5C5C65;
    public static final int DARK_SECONDARY = 0xFFB8B8BF;

    public static int welcomeWidth(int available, int maximum) {
        return Math.max(0, Math.min(available, maximum));
    }

    public static float scaled(float scale, float size, float limit) {
        return Math.min(size * Math.max(1f, scale), limit);
    }
}
