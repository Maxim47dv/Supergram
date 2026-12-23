package org.telegram.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ActionBar.Theme;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.ui.SupergramGlass.accent;
import static org.telegram.ui.SupergramGlass.alpha;
import static org.telegram.ui.SupergramGlass.tile;

/** Small, theme-aware controls shared by the chat sheet and preferences. */
final class SupergramViews {
    private SupergramViews() {}

    static int ink() { return Theme.getColor(Theme.key_windowBackgroundWhiteBlackText); }
    static int paper() { return Theme.getColor(Theme.key_windowBackgroundWhite); }
    static int muted() { return alpha(ink(), 174); }

    static LinearLayout column(Context context) {
        LinearLayout c = new LinearLayout(context);
        c.setOrientation(LinearLayout.VERTICAL);
        return c;
    }

    static TextView label(Context context, String value, int size, int color, boolean bold) {
        TextView v = new TextView(context);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        if (bold) v.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return v;
    }

    static RippleDrawable ripple(int radius) {
        return new RippleDrawable(ColorStateList.valueOf(alpha(accent(), 35)), null, tile(radius, Color.WHITE));
    }

    static final class Chevron extends org.telegram.ui.ActionBar.BackDrawable {
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        Chevron() {
            super(false);
            stroke.setStrokeWidth(dp(2.6f));
            stroke.setStrokeCap(Paint.Cap.ROUND);
            stroke.setColor(accent());
        }

        @Override public void setColor(int value) {
            super.setColor(value);
            if (value != Color.TRANSPARENT) stroke.setColor(value);
        }

        @Override public void setAlpha(int value) {
            super.setAlpha(value);
            stroke.setAlpha(value);
        }

        @Override public void draw(Canvas canvas) {
            if (!SupergramGlass.ios() || getRotation() != 0) {
                super.draw(canvas);
                return;
            }
            float cx = getBounds().exactCenterX(), cy = getBounds().exactCenterY();
            float x = org.telegram.messenger.LocaleController.isRTL ? -dp(4.5f) : dp(4.5f);
            canvas.drawLine(cx + x, cy - dp(9), cx - x, cy, stroke);
            canvas.drawLine(cx - x, cy, cx + x, cy + dp(9), stroke);
        }
    }

    static ImageView icon(Context context, int resId, int color) {
        ImageView view = new ImageView(context);
        view.setImageResource(resId);
        view.setColorFilter(color);
        view.setScaleType(ImageView.ScaleType.FIT_CENTER);
        view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return view;
    }

    static ImageView tileIcon(Context context, int resId, int color) {
        ImageView icon = icon(context, resId, Color.WHITE);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[] {SupergramGlass.blend(color, Color.WHITE, 19), color});
        bg.setCornerRadius(dp(8));
        icon.setBackground(bg);
        icon.setPadding(dp(5), dp(5), dp(5), dp(5));
        return icon;
    }

    static void segment(LinearLayout bar, String[] titles, int selected, java.util.function.IntConsumer onChange) {
        bar.removeAllViews();
        bar.setPadding(dp(3), dp(3), dp(3), dp(3));
        bar.setBackground(tile(14, alpha(ink(), 21)));
        Context context = bar.getContext();
        for (int i = 0; i < titles.length; i++) {
            final int index = i;
            boolean current = i == selected;
            TextView button = label(context, titles[i], 14, ink(), current);
            button.setMinHeight(dp(39));
            button.setPadding(dp(7), dp(5), dp(7), dp(5));
            button.setGravity(Gravity.CENTER);
            button.setSelected(current);
            if (current) {
                button.setBackground(tile(11, Theme.isCurrentThemeDark() ? 0xFF515159 : 0xFFFFFFFF));
                button.setElevation(dp(2));
            } else {
                button.setBackground(ripple(11));
            }
            button.setOnClickListener(v -> { if (!current) onChange.accept(index); });
            bar.addView(button, new LinearLayout.LayoutParams(-2, -2, 1));
        }
    }

    /** Draw a 49 by 30 point switch inside a full 52 by 48 touch target. */
    static final class Toggle extends CompoundButton {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private ValueAnimator animator;
        private float fraction;

        Toggle(Context context) {
            super(context);
            setButtonDrawable(null);
            setBackground(null);
            setPadding(0, 0, 0, 0);
            setMinWidth(dp(52));
            setMinHeight(dp(48));
            setGravity(Gravity.CENTER);
            setClickable(true);
            setFocusable(true);
        }

        @Override public CharSequence getAccessibilityClassName() {
            return android.widget.Switch.class.getName();
        }

        @Override public void setChecked(boolean value) {
            super.setChecked(value);
            float target = value ? 1f : 0f;
            if (animator != null) animator.cancel();
            if (!isLaidOut() || !SharedConfig.animationsEnabled()
                    || Build.VERSION.SDK_INT >= 26 && !ValueAnimator.areAnimatorsEnabled()) {
                fraction = target;
                invalidate();
                return;
            }
            animator = ValueAnimator.ofFloat(fraction, target);
            animator.setDuration(190);
            animator.addUpdateListener(a -> {
                fraction = (float) a.getAnimatedValue();
                invalidate();
            });
            animator.start();
        }

        @Override protected void onDetachedFromWindow() {
            if (animator != null) animator.cancel();
            fraction = isChecked() ? 1 : 0;
            super.onDetachedFromWindow();
        }

        @Override protected void onDraw(Canvas canvas) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            float radius = dp(15), travel = dp(9.5f);
            float dx = (fraction * 2 - 1) * travel * (getLayoutDirection() == LAYOUT_DIRECTION_RTL ? -1 : 1);
            int off = Theme.isCurrentThemeDark() ? 0xFF44444A : 0xFFD8D8DE;
            int on = Theme.isCurrentThemeDark() ? 0xFF30D158 : 0xFF31BF5B;
            paint.setColor(SupergramGlass.blend(off, on, Math.round(fraction * 100)));
            canvas.drawRoundRect(cx - radius - travel, cy - radius, cx + radius + travel, cy + radius,
                    radius, radius, paint);
            paint.setColor(0x23000000);
            canvas.drawCircle(cx + dx, cy + dp(1), dp(13.5f), paint);
            paint.setColor(Color.WHITE);
            canvas.drawCircle(cx + dx, cy, dp(13), paint);
            if (isFocused() || isPressed()) {
                paint.setColor(alpha(accent(), 50));
                canvas.drawCircle(cx + dx, cy, dp(12), paint);
            }
        }
    }
}
