package org.telegram.messenger;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Collection;
import java.util.List;

/** Local references into one conversation. Only the user's own label may contain text. */
public final class SupergramIslandBook {
    public static final int CAPACITY = 64;
    public static final int MAX_NOTE = 160;
    public static final int BOOKMARK = 0, TODO = 1, DONE = 2;

    public static final class Entry {
        public final int id, date, state;
        public final String note;

        private Entry(int id, int date, int state, String note) {
            this.id = id;
            this.date = date;
            this.state = state;
            this.note = note;
        }
    }

    private final ArrayList<Entry> entries = new ArrayList<>();

    public static String key(long owner, long dialog, long thread) {
        if (owner <= 0 || dialog == 0) throw new IllegalArgumentException("Чат недоступен");
        return "supergram_island_1_" + owner + "_" + dialog + "_" + thread;
    }

    public SupergramIslandBook(String raw) {
        if (raw == null) return;
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length() && entries.size() < CAPACITY; i++) {
                JSONArray row = array.optJSONArray(i);
                if (row == null || row.length() != 4 || !(row.opt(3) instanceof String)) continue;
                int id = integer(row.opt(0)), date = integer(row.opt(1)), state = integer(row.opt(2));
                String note = row.optString(3, "").trim();
                if (valid(id, date, state, note) && find(id) == null) {
                    entries.add(new Entry(id, date, state, note));
                }
            }
        } catch (JSONException ignored) {
            // A damaged record must never stop the conversation from opening.
        }
    }

    private static int integer(Object value) {
        if (!(value instanceof Number)) return -1;
        Number n = (Number) value;
        return n.doubleValue() == n.intValue() ? n.intValue() : -1;
    }

    private static boolean valid(int id, int date, int state, String note) {
        return id > 0 && date > 0 && state >= BOOKMARK && state <= DONE && note.length() <= MAX_NOTE;
    }

    public List<Entry> all() { return Collections.unmodifiableList(entries); }

    public Entry find(int id) {
        for (int i = 0; i < entries.size(); i++) {
            Entry e = entries.get(i);
            if (e.id == id) return e;
        }
        return null;
    }

    public int count(int state) {
        int n = 0;
        for (Entry e : entries) if (e.state == state) n++;
        return n;
    }

    public void put(int id, int date, int state, String label) {
        String note = label == null ? "" : label.trim();
        if (!valid(id, date, state, note)) throw new IllegalArgumentException("Проверьте подпись и сообщение");
        Entry previous = find(id);
        if (previous == null && entries.size() >= CAPACITY) {
            throw new IllegalArgumentException("В этом чате уже 64 метки. Уберите одну, чтобы добавить новую.");
        }
        Entry entry = new Entry(id, date, state, note);
        if (previous == null) entries.add(0, entry);
        else entries.set(entries.indexOf(previous), entry);
    }

    public boolean remove(int id) {
        return entries.remove(find(id));
    }

    public boolean removeDeleted(Collection<Integer> ids) {
        boolean changed = false;
        for (int i = entries.size() - 1; i >= 0; i--) {
            if (ids.contains(entries.get(i).id)) {
                entries.remove(i);
                changed = true;
            }
        }
        return changed;
    }

    public String serialize() {
        JSONArray array = new JSONArray();
        for (Entry e : entries) {
            array.put(new JSONArray().put(e.id).put(e.date).put(e.state).put(e.note));
        }
        return array.toString();
    }
}
