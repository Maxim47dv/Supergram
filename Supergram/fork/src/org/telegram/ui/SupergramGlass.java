package org.telegram.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.ui.ActionBar.Theme;

import static org.telegram.messenger.AndroidUtilities.dp;

/** Shared rendering for the inbox, conversation surfaces and appearance preview. */
public final class SupergramGlass {
    static final String[] NAMES = {"Прилив", "Ирис", "Закат", "Хвоя", "Лёд"};
    private static final int DEFAULT_PALETTE = 4;
    private static final int[][] PALETTES = {
        {0xFF00728A, 0xFF54DEEB, 0xFF28C7CF, 0xFF5A79E7},
        {0xFF6741B7, 0xFFCAB2FF, 0xFFAB86FC, 0xFFEA82BE},
        {0xFFAB4028, 0xFFFFB498, 0xFFFF9357, 0xFFEB5D85},
        {0xFF136C51, 0xFF67ECC2, 0xFF29CA98, 0xFF54ABC3},
        {0xFF005ECC, 0xFF85C4FF, 0xFF2796FF, 0xFF7065F5}
    };
    static final int DEFAULT_LEVEL = 58;
    private static int palette;
    private static int level = DEFAULT_LEVEL;
    private static boolean enabled = true;
    private static boolean hidden;
    private static boolean ios = true, islandButton = true, showCount = true, showTitles = true;
    private static int generation;
    private static boolean initialized;

    private SupergramGlass() {}

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("supergram_extra", Context.MODE_PRIVATE);
    }

    private static void load() {
        if (initialized || ApplicationLoader.applicationContext == null) return;
        SharedPreferences store = prefs();
        palette = Math.max(0, Math.min(PALETTES.length - 1, store.getInt("glass_palette", DEFAULT_PALETTE)));
        level = Math.max(0, Math.min(100, store.getInt("glass_level", DEFAULT_LEVEL)));
        enabled = store.getBoolean("glass_enabled", true);
        hidden = store.getBoolean("mask_dialog_preview", false);
        ios = store.getBoolean("ios_bubbles", true);
        islandButton = store.getBoolean("island_button", true);
        showCount = store.getBoolean("island_count", true);
        showTitles = store.getBoolean("island_titles", true);
        initialized = true;
        generation++;
    }

    public static boolean enabled() { load(); return enabled; }
    public static boolean masked() { load(); return hidden; }
    public static int generation() { load(); return generation; }
    static int palette() { load(); return palette; }
    static int level() { load(); return level; }
    public static boolean ios() { load(); return ios; }
    static boolean islandButton() { load(); return islandButton; }
    static boolean showCount() { load(); return showCount; }
    static boolean showTitles() { load(); return showTitles; }

    static void setIos(boolean value) {
        load();
        ios = value;
        prefs().edit().putBoolean("ios_bubbles", value).apply();
        generation++;
    }

    static void setIslandButton(boolean value) {
        load();
        islandButton = value;
        prefs().edit().putBoolean("island_button", value).apply();
    }

    static void setShowCount(boolean value) {
        load();
        showCount = value;
        prefs().edit().putBoolean("island_count", value).apply();
    }

    static void setShowTitles(boolean value) {
        load();
        showTitles = value;
        prefs().edit().putBoolean("island_titles", value).apply();
    }

    static void setPalette(int value) {
        load();
        if (value < 0 || value >= PALETTES.length || value == palette) return;
        palette = value;
        prefs().edit().putInt("glass_palette", value).apply();
        generation++;
    }

    static void setLevel(int value) {
        load();
        level = Math.max(0, Math.min(100, value));
        prefs().edit().putInt("glass_level", level).apply();
        generation++;
    }

    static void setEnabled(boolean value) {
        load();
        enabled = value;
        prefs().edit().putBoolean("glass_enabled", enabled).apply();
        generation++;
    }

    static void setMasked(boolean value) {
        load();
        hidden = value;
        prefs().edit().putBoolean("mask_dialog_preview", value).apply();
    }

    static void resetAppearance() {
        load();
        enabled = true;
        ios = true;
        palette = DEFAULT_PALETTE;
        level = DEFAULT_LEVEL;
        prefs().edit().remove("glass_enabled").remove("glass_level").remove("glass_palette").remove("ios_bubbles").apply();
        generation++;
    }

    static int accent() {
        return SupergramIos.enabled() ? SupergramIos.tint() : PALETTES[palette()][Theme.isCurrentThemeDark() ? 1 : 0];
    }

    static int swatch(int index) { return PALETTES[index][2]; }
    static int secondary(int index) { return PALETTES[index][3]; }

    static int alpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    static int blend(int base, int tint, int percent) {
        int keep = 100 - percent;
        return Color.argb(Color.alpha(base),
                (Color.red(base) * keep + Color.red(tint) * percent) / 100,
                (Color.green(base) * keep + Color.green(tint) * percent) / 100,
                (Color.blue(base) * keep + Color.blue(tint) * percent) / 100);
    }

    /** Respect opaque accessibility fallbacks and the transparent parts of Telegram's blur masks. */
    public static int frosted(int color) {
        int opacity = Color.alpha(color);
        if (!enabled() || opacity == 255 || opacity == 0) return color;
        int adjusted = opacity + Math.round((255 - opacity) * (1f - level / 55f));
        return alpha(blend(color, swatch(palette), 7), Math.max(Math.min(opacity, 96), adjusted));
    }

    public static float bubbleOpacity() {
        return enabled() ? 1f - level * (ios ? 0.00155f : 0.0022f) : 1f;
    }

    /** Keep the theme's light/dark contrast, custom gradient stops and selection state. */
    public static int bubbleColor(int key, int original) {
        if (!ios() || Color.alpha(original) == 0) return original;
        boolean incoming = key == Theme.key_chat_inBubble || key == Theme.key_chat_inBubbleSelected;
        boolean outgoing = key == Theme.key_chat_outBubble || key == Theme.key_chat_outBubbleSelected;
        boolean gradient = key == Theme.key_chat_outBubbleGradient1 || key == Theme.key_chat_outBubbleGradient2
                || key == Theme.key_chat_outBubbleGradient3;
        if (!incoming && !outgoing && !gradient) return original;
        boolean selected = key == Theme.key_chat_inBubbleSelected || key == Theme.key_chat_outBubbleSelected;
        boolean light = Color.red(original) * 3 + Color.green(original) * 6 + Color.blue(original) > 1480;
        if (incoming) return blend(original, light ? 0xFFE7E7EC : 0xFF2C2C30, selected ? 28 : 80);
        int tint = gradient ? secondary(palette) : swatch(palette);
        int target = blend(light ? 0xFFFFFFFF : 0xFF0C1426, tint, light ? 30 : 48);
        return blend(original, target, selected ? 32 : gradient ? 42 : 80);
    }

    public static int radius(int original) {
        return ios() ? 20 : original;
    }

    static GradientDrawable surface(int radius, int intensity) {
        GradientDrawable background = new GradientDrawable();
        int base = Theme.getColor(Theme.key_windowBackgroundWhite);
        int opacity = enabled() ? 255 - intensity : 255;
        background.setColor(alpha(base, opacity));
        background.setCornerRadius(dp(radius));
        background.setStroke(1, alpha(Theme.isCurrentThemeDark() ? Color.WHITE : accent(),
                Theme.isCurrentThemeDark() ? 45 : 35));
        return background;
    }

    static GradientDrawable tile(int radius, int color) {
        GradientDrawable tile = new GradientDrawable();
        tile.setColor(color);
        tile.setCornerRadius(dp(radius));
        return tile;
    }

    /** Drawn after swipe translation. The same paint is reused between frames. */
    public static void row(Canvas canvas, Paint paint, int width, int height, boolean pinned, boolean unread, boolean separator, int textInset) {
        boolean night = Theme.isCurrentThemeDark();
        int base = Theme.getColor(Theme.key_windowBackgroundWhite);
        int fill = blend(base, swatch(palette), pinned ? 10 : unread ? 4 : 0);
        if (ios) {
            paint.setStyle(Paint.Style.FILL);
            // The list backdrop already supplies the paper. Keep pressed/selection states visible.
            if (unread && !pinned) {
                paint.setColor(alpha(accent(), night ? 16 : 8));
                canvas.drawRect(0, 0, width, height, paint);
            }
            if (!separator) return;
            paint.setColor(Theme.getColor(Theme.key_divider));
            float start = Math.min(width, textInset);
            if (org.telegram.messenger.LocaleController.isRTL) {
                canvas.drawRect(0, height - 1, width - start, height, paint);
            } else {
                canvas.drawRect(start, height - 1, width, height, paint);
            }
            return;
        }
        int inset = dp(6);
        float radius = dp(19);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(alpha(fill, 255 - level * 108 / 100));
        canvas.drawRoundRect(inset, dp(2), width - inset, height - dp(2), radius, radius, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(pinned ? dp(1) : 1);
        paint.setColor(pinned ? alpha(accent(), 98) : alpha(night ? Color.WHITE : accent(), night ? 36 : 29));
        canvas.drawRoundRect(inset, dp(2), width - inset, height - dp(2), radius, radius, paint);
        paint.setStyle(Paint.Style.FILL);
    }

    public static void mask(Canvas canvas, Paint paint, int width, int start, int top, boolean rtl) {
        int length = Math.min(dp(88), width - start - dp(84));
        if (length <= 0) return;
        int x = rtl ? width - start - length : start;
        int y = top + dp(5);
        paint.setColor(alpha(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText), 58));
        paint.setStyle(Paint.Style.FILL);
        canvas.drawRoundRect(x, y, x + length, y + dp(7), dp(4), dp(4), paint);
    }

    public static void refreshRows(View view) {
        view.setContentDescription(null);
        view.invalidate();
    }

    /** Two stationary pools of light, cached until the theme, palette or bounds change. */
    public static final class Backdrop extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private Shader gradient, glow;
        private int lastGeneration = -1;
        private int lastBase;
        private int opacity = 255;

        @Override public void draw(Canvas canvas) {
            Rect bounds = getBounds();
            if (bounds.isEmpty()) return;
            int base = Theme.getColor(Theme.key_windowBackgroundWhite);
            if (!enabled() || SupergramIos.enabled()) {
                paint.setShader(null);
                paint.setColor(base);
                paint.setAlpha(opacity);
                canvas.drawRect(bounds, paint);
                return;
            }
            if (gradient == null || lastGeneration != generation || lastBase != base) {
                lastGeneration = generation;
                lastBase = base;
                int first = swatch(palette);
                int second = secondary(palette);
                boolean dark = Theme.isCurrentThemeDark();
                gradient = new LinearGradient(bounds.left, bounds.top, bounds.right, bounds.bottom,
                        new int[] {blend(base, first, dark ? 22 : 27), blend(base, second, dark ? 14 : 19),
                                blend(base, first, dark ? 9 : 12)}, null, Shader.TileMode.CLAMP);
                glow = new RadialGradient(bounds.right, bounds.top + bounds.height() * 0.28f,
                        bounds.width() * 0.86f, alpha(second, dark ? 46 : 64), alpha(second, 0),
                        Shader.TileMode.CLAMP);
            }
            paint.setAlpha(opacity);
            paint.setShader(gradient);
            canvas.drawRect(bounds, paint);
            paint.setShader(glow);
            canvas.drawRect(bounds, paint);
        }

        @Override protected void onBoundsChange(Rect bounds) { gradient = null; }
        @Override public void setAlpha(int value) { opacity = value; invalidateSelf(); }
        @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter); invalidateSelf(); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
