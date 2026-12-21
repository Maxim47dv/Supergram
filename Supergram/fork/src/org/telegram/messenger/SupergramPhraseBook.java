package org.telegram.messenger;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A bounded, ordered set of local plain-text replies. Index zero is shown first. */
public final class SupergramPhraseBook {
    public static final int CAPACITY = 24;
    public static final int MAX_LENGTH = 1000;
    private final ArrayList<String> entries = new ArrayList<>();

    public SupergramPhraseBook(String saved) {
        if (saved == null) {
            Collections.addAll(entries, "Спасибо!", "Сейчас занят, отвечу позже.", "Уже в пути!");
            return;
        }
        try {
            JSONArray array = new JSONArray(saved);
            for (int i = 0; i < array.length() && entries.size() < CAPACITY; i++) {
                Object item = array.opt(i);
                if (item instanceof String) {
                    String value = ((String) item).trim();
                    if (value.length() <= MAX_LENGTH && !value.isEmpty() && !entries.contains(value)) {
                        entries.add(value);
                    }
                }
            }
        } catch (JSONException ignored) {
            // A malformed local preference must not prevent opening the editor.
        }
    }

    public List<String> entries() {
        return Collections.unmodifiableList(entries);
    }

    public void put(int index, String text) {
        String value = text.trim();
        if (value.isEmpty()) throw new IllegalArgumentException("Напишите фразу");
        if (value.length() > MAX_LENGTH) throw new IllegalArgumentException("Максимум 1000 символов");
        int existing = entries.indexOf(value);
        if (existing >= 0 && existing != index) throw new IllegalArgumentException("Эта фраза уже есть");
        if (index == -1) {
            if (entries.size() >= CAPACITY) throw new IllegalArgumentException("Сохранено уже 24 фразы");
            entries.add(value);
        } else {
            entries.set(index, value);
        }
    }

    public void moveToTop(int index) {
        entries.add(0, entries.remove(index));
    }

    public void remove(int index) {
        entries.remove(index);
    }

    public String serialize() {
        return new JSONArray(entries).toString();
    }
}
