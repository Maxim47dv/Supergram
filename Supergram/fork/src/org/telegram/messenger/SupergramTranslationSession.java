package org.telegram.messenger;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/** Private to one translation window. No persistent/shared message or model cache. */
public final class SupergramTranslationSession {
    private static final int MAX_ENTRIES = 48, MAX_CHARS = 65536;
    private final LinkedHashMap<String, String> recent = new LinkedHashMap<>(16, 0.75f, true);
    private int characters;

    // A session has exactly one language; the window clears it on every language change.
    public String find(String text) { return recent.get(text); }

    public void remember(String text, String result) {
        if (text == null || result == null || text.isEmpty() || result.isEmpty()
                || (long) text.length() + result.length() > MAX_CHARS) return;
        String old = recent.put(text, result);
        if (old != null) characters -= text.length() + old.length();
        characters += text.length() + result.length();
        Iterator<Map.Entry<String, String>> iterator = recent.entrySet().iterator();
        while ((recent.size() > MAX_ENTRIES || characters > MAX_CHARS) && iterator.hasNext()) {
            Map.Entry<String, String> first = iterator.next();
            characters -= first.getKey().length() + first.getValue().length();
            iterator.remove();
        }
    }

    public void clear() { recent.clear(); characters = 0; }

    /** Releases the screen callback immediately. ML Kit Tasks finish their current step normally. */
    public static final class Request<T> {
        private T callback;
        public Request(T callback) { this.callback = callback; }
        public synchronized boolean active() { return callback != null; }
        public synchronized void cancel() { callback = null; }
        public synchronized T take() {
            T current = callback;
            callback = null;
            return current;
        }
    }
}
