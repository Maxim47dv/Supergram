package org.telegram.ui;

import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import org.telegram.messenger.SupergramTapGate;
import org.telegram.ui.ActionBar.BaseFragment;

/** Invisible listener on the existing gear. All calls and deferred navigation run on the UI thread. */
final class SupergramGearGesture implements View.OnAttachStateChangeListener {
    private final View gear;
    private final BaseFragment owner;
    private final SupergramTapGate sequence = new SupergramTapGate(SupergramTapGate.GEAR_GAP_MS);
    private final Runnable ordinary = this::openOrdinary;
    private boolean rejectGesture;

    SupergramGearGesture(View gear, BaseFragment owner) {
        this.gear = gear;
        this.owner = owner;
        gear.addOnAttachStateChangeListener(this);
        // Observe, but do not consume touch: ordinary clicks/keyboard/accessibility
        // and Telegram's long-press action still go through their normal paths.
        gear.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    rejectGesture = false;
                    v.removeCallbacks(ordinary); // Never open Settings under a finger held for masking.
                    break;
                case MotionEvent.ACTION_CANCEL:
                case MotionEvent.ACTION_POINTER_DOWN:
                    rejectGesture = true;
                    cancel();
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (event.getX() < 0 || event.getY() < 0
                            || event.getX() >= v.getWidth() || event.getY() >= v.getHeight()) {
                        rejectGesture = true;
                        cancel();
                    }
                    break;
                default:
                    break;
            }
            return false;
        });
        gear.setOnClickListener(v -> {
            if (rejectGesture) { rejectGesture = false; return; }
            v.removeCallbacks(ordinary);
            if (!canOpen()) { cancel(); return; }
            if (sequence.tap(SystemClock.uptimeMillis())) {
                owner.presentFragment(new SupergramSecretMenuActivity());
            } else {
                // A short quiet gap resolves one (or an incomplete run of) clicks normally.
                v.postDelayed(ordinary, SupergramTapGate.GEAR_GAP_MS);
            }
        });
    }

    private boolean canOpen() {
        if (owner.isPaused() || owner.getParentLayout() == null
                || !gear.isAttachedToWindow() || !gear.isShown() || !gear.hasWindowFocus()) return false;
        BaseFragment top = owner.getParentLayout().getLastFragment();
        // In the main tab pager, DialogsActivity is a child, not the last stack fragment.
        // Confirm the pager itself is on top and this is its current visible child.
        boolean visible = top == owner || (top instanceof ViewPagerActivity
                && ((ViewPagerActivity) top).getCurrentVisibleFragment() == owner);
        return visible && (owner.getVisibleDialog() == null || !owner.getVisibleDialog().isShowing())
                && (top == owner || top.getVisibleDialog() == null || !top.getVisibleDialog().isShowing());
    }

    private void openOrdinary() {
        sequence.reset();
        if (canOpen()) owner.presentFragment(new SupergramSettingsActivity());
    }

    void cancel() {
        gear.removeCallbacks(ordinary);
        sequence.reset();
    }

    @Override public void onViewAttachedToWindow(View ignored) {}
    @Override public void onViewDetachedFromWindow(View ignored) { cancel(); }
}
