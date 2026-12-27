package org.telegram.messenger;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

import org.telegram.tgnet.ConnectionsManager;

/** One local snapshot on demand. No probes, callbacks, DNS, sensitive identifiers or logs. */
public final class SupergramSecretDiagnostics {
    private SupergramSecretDiagnostics() {}

    static final int WIFI = 1, MOBILE = 2, ETHERNET = 4, BLUETOOTH = 8, VPN = 16;

    /** Reads only public connectivity flags, Telegram's cached state and the proxy switch.
     * Android validation is not a reachability test for Telegram.
     */
    public static String describe(Context context, int account) {
        String route = "Сеть: нет данных";
        if (context != null) {
            try {
                ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
                if (cm != null) {
                    Network active = cm.getActiveNetwork();
                    if (active == null) {
                        route = "Сеть: нет активного подключения";
                    } else {
                        NetworkCapabilities cap = cm.getNetworkCapabilities(active);
                        if (cap != null) {
                            int flags = 0;
                            if (cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) flags |= WIFI;
                            if (cap.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) flags |= MOBILE;
                            if (cap.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) flags |= ETHERNET;
                            if (cap.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH)) flags |= BLUETOOTH;
                            if (cap.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) flags |= VPN;
                            route = network(flags, cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
                                    cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
                                    !cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED));
                        }
                    }
                }
            } catch (RuntimeException unavailable) {
                // Permission or network state can change between the two framework queries.
            }
        }
        int state = -1;
        if (account >= 0 && account < UserConfig.MAX_ACCOUNT_COUNT) {
            try { state = ConnectionsManager.getInstance(account).getConnectionState(); }
            catch (RuntimeException unavailable) { /* Report independently of the OS data. */ }
        }
        Boolean proxy = null;
        try { proxy = MessagesController.getGlobalMainSettings().getBoolean("proxy_enabled", false); }
        catch (RuntimeException unavailable) { /* No fallback to reading proxy configuration. */ }
        return route + "\nTelegram: " + telegram(state) + "\nПрокси в настройках: "
                + (proxy == null ? "нет данных" : proxy ? "включён" : "выключен");
    }

    static String network(int flags, boolean internet, boolean validated, boolean metered) {
        StringBuilder types = new StringBuilder();
        add(types, flags, WIFI, "Wi-Fi");
        add(types, flags, MOBILE, "мобильная");
        add(types, flags, ETHERNET, "Ethernet");
        add(types, flags, BLUETOOTH, "Bluetooth");
        add(types, flags, VPN, "VPN");
        return "Сеть: " + (types.length() == 0 ? "другой транспорт" : types.toString())
                + "\nИнтернет по данным Android: "
                + (validated ? "доступ подтверждён" : internet ? "доступ не подтверждён" : "не заявлен сетью")
                + "\nЛимитная сеть: " + (metered ? "да" : "нет")
                + "\nVPN для приложения: " + ((flags & VPN) != 0 ? "да" : "нет");
    }

    private static void add(StringBuilder builder, int flags, int mask, String value) {
        if ((flags & mask) == 0) return;
        if (builder.length() != 0) builder.append(" + ");
        builder.append(value);
    }

    static String telegram(int state) {
        switch (state) {
            case ConnectionsManager.ConnectionStateConnected: return "подключён";
            case ConnectionsManager.ConnectionStateConnecting: return "устанавливается соединение";
            case ConnectionsManager.ConnectionStateWaitingForNetwork: return "ожидание сети";
            case ConnectionsManager.ConnectionStateConnectingToProxy: return "подключение к прокси";
            case ConnectionsManager.ConnectionStateUpdating: return "обновление данных";
            default: return "нет данных";
        }
    }
}
