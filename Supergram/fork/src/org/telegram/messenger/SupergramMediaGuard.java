package org.telegram.messenger;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Build;
import android.os.PowerManager;

/** App-local settings. No network calls, polling, file walking, deletion or extra permission. */
public final class SupergramMediaGuard {
    private static final String KEY = "sg_auto_download_conditions_v1";
    // 0=off/clear, 1=paused, -1=refresh on next decision. Volatile fast path for chat cells.
    private static volatile int cachedPause = -1;
    private static volatile int enabled = -1;
    private static ConnectivityManager.NetworkCallback networkListener;

    private SupergramMediaGuard() {}

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("supergram_extra", Context.MODE_PRIVATE);
    }

    private static synchronized int initOptions() {
        if (enabled < 0) enabled = prefs().getInt(KEY, 0);
        return enabled;
    }

    private static int options() {
        int flags = enabled;
        return flags < 0 ? initOptions() : flags;
    }

    public static boolean isEnabled(int flag) {
        return SupergramMediaPolicy.validFlag(flag) && (options() & flag) != 0;
    }

    public static void setEnabled(int flag, boolean value) {
        synchronized (SupergramMediaGuard.class) {
            int flags = SupergramMediaPolicy.with(options(), flag, value);
            if (flags == enabled) return;
            prefs().edit().putInt(KEY, flags).apply();
            enabled = flags;
            cachedPause = -1;
        }
        recheckAccounts();
    }

    private static void recheckAccounts() {
        AndroidUtilities.runOnUIThread(() -> {
            for (int i = 0; i < UserConfig.MAX_ACCOUNT_COUNT; i++) {
                if (UserConfig.getInstance(i).isClientActivated()) {
                    DownloadController.getInstance(i).checkAutodownloadSettings();
                }
            }
        });
    }

    static synchronized void invalidate() { cachedPause = -1; }

    static boolean paused() {
        int result = cachedPause;
        return result < 0 ? calculatePause() : result != 0;
    }

    // Changes such as marking the same Wi-Fi SSID as metered need not cause
    // CONNECTIVITY_ACTION. Subscribe only while the user has this option on.
    // Caller holds the class lock. Other conditions still use system broadcasts.
    private static void syncNetworkListener(Context ctx, boolean wanted) {
        if (Build.VERSION.SDK_INT < 24 || wanted == (networkListener != null)) return;
        try {
            ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return;
            if (!wanted) {
                ConnectivityManager.NetworkCallback listener = networkListener;
                networkListener = null;
                cm.unregisterNetworkCallback(listener);
                return;
            }
            ConnectivityManager.NetworkCallback listener = new ConnectivityManager.NetworkCallback() {
                private Boolean lastMetered;
                @Override public void onCapabilitiesChanged(Network network, NetworkCapabilities caps) {
                    boolean metered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED);
                    synchronized (SupergramMediaGuard.class) {
                        if (this != networkListener || (lastMetered != null && lastMetered == metered)) return;
                        lastMetered = metered;
                        cachedPause = -1;
                    }
                    recheckAccounts();
                }
            };
            cm.registerDefaultNetworkCallback(listener);
            networkListener = listener;
        } catch (RuntimeException ignored) { /* The existing connectivity broadcast remains the fallback. */ }
    }

    @SuppressWarnings("deprecation")
    private static synchronized boolean calculatePause() {
        if (cachedPause >= 0) return cachedPause == 1;
        int flags = options();
        int active = 0;
        Context ctx = ApplicationLoader.applicationContext;
        syncNetworkListener(ctx, (flags & SupergramMediaPolicy.METERED) != 0);
        if ((flags & SupergramMediaPolicy.METERED) != 0) {
            try {
                ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
                if (cm != null && cm.isActiveNetworkMetered()) active |= SupergramMediaPolicy.METERED;
            } catch (RuntimeException ignored) { /* Keep Telegram's behavior if the OS cannot answer. */ }
        }
        if ((flags & SupergramMediaPolicy.POWER_SAVE) != 0) {
            try {
                PowerManager pm = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
                if (pm != null && pm.isPowerSaveMode()) active |= SupergramMediaPolicy.POWER_SAVE;
            } catch (RuntimeException ignored) { /* Independent of other conditions. */ }
        }
        if ((flags & SupergramMediaPolicy.STORAGE_LOW) != 0) {
            try {
                // The system low-storage sticky broadcast is available at run time;
                // no manifest receiver or arbitrary threshold for the user's phone.
                if (ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_DEVICE_STORAGE_LOW)) != null)
                    active |= SupergramMediaPolicy.STORAGE_LOW;
            } catch (RuntimeException ignored) { /* Do not block manual or automatic access on OEM failures. */ }
        }
        cachedPause = SupergramMediaPolicy.blocks(flags, active) ? 1 : 0;
        return cachedPause == 1;
    }
}
