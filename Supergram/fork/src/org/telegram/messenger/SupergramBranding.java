package org.telegram.messenger;

/** App-owned chrome only: never rewrite chats, messages, or service names. */
public final class SupergramBranding {
    private SupergramBranding() {}

    public static CharSequence headerTitle(CharSequence title) {
        if (title == null) {
            return null;
        }
        String value = title.toString().trim();
        if (value.equalsIgnoreCase("Telegram") || value.equalsIgnoreCase("Telegram Beta")
                || value.equalsIgnoreCase("Телеграм")) {
            return "Supergram";
        }
        if (value.equalsIgnoreCase("Telegram...") || value.equalsIgnoreCase("Телеграм...")) {
            return "Supergram...";
        }
        if (value.equalsIgnoreCase("Telegram…") || value.equalsIgnoreCase("Телеграм…")) {
            return "Supergram…";
        }
        // Preserve the original CharSequence including formatting spans.
        return title;
    }
}
