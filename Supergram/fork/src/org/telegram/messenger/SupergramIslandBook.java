package org.telegram.messenger;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Collection;
import java.util.List;
import java.util.Set;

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

    // UI order is insertion order, but message cells query arbitrary ids while scrolling.
    // Keep immutable entries in a second, id-sorted view; no boxing in the draw path.
    private final ArrayList<Entry> entries = new ArrayList<>();
    private final List<Entry> view = Collections.unmodifiableList(entries);
    private final ArrayList<Entry> byId = new ArrayList<>();
    private final int[] counts = new int[3];
    // A fully populated v1 book is under this even if every label character needs
    // a six-character JSON escape. Never parse a giant, corrupted preferences value.
    private static final int MAX_STORED_CHARS = 128 * 1024;

    private static boolean safeToDecode(String raw) {
        if (raw == null || raw.length() > MAX_STORED_CHARS) return false;
        // org.json recursively decodes arrays/objects. Valid books need only depth 2.
        // Allow modest malformed rows (the row validator can skip them) but never
        // hand unbounded recursion to the Android JSON parser on the chat UI thread.
        int depth = 0;
        boolean quoted = false, escaped = false;
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (quoted) {
                if (escaped) escaped = false;
                else if (c == '\\') escaped = true;
                else if (c == '"') quoted = false;
            } else if (c == '"') quoted = true;
            else if (c == '\'' || c == '/' || c == '#') return false; // v1 writes strict JSON
            else if (c == '[' || c == '{') {
                if (++depth > 12) return false;
            } else if (c == ']' || c == '}') {
                if (--depth < 0) return false;
            }
        }
        return !quoted && depth == 0;
    }

    public static String key(long owner, long dialog, long thread) {
        if (owner <= 0 || dialog == 0) throw new IllegalArgumentException("Чат недоступен");
        return "supergram_island_1_" + owner + "_" + dialog + "_" + thread;
    }

    public SupergramIslandBook(String raw) {
        if (!safeToDecode(raw)) return;
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length() && entries.size() < CAPACITY; i++) {
                JSONArray row = array.optJSONArray(i);
                if (row == null || row.length() != 4 || !(row.opt(3) instanceof String)) continue;
                int id = integer(row.opt(0)), date = integer(row.opt(1)), state = integer(row.opt(2));
                String note = row.optString(3, "").trim();
                if (!valid(id, date, state, note)) continue;
                int at = position(id);
                if (at < 0) {
                    Entry entry = new Entry(id, date, state, note);
                    entries.add(entry);
                    byId.add(~at, entry);
                    counts[state]++;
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

    public List<Entry> all() { return view; }

    /** Existing index, or the complemented insertion index on a miss. */
    private int position(int id) {
        int low = 0, high = byId.size() - 1;
        while (low <= high) {
            int mid = (low + high) >>> 1;
            int other = byId.get(mid).id;
            if (other < id) low = mid + 1;
            else if (other > id) high = mid - 1;
            else return mid;
        }
        return ~low;
    }

    public Entry find(int id) {
        int at = position(id);
        return at < 0 ? null : byId.get(at);
    }

    public int count(int state) {
        return state >= BOOKMARK && state <= DONE ? counts[state] : 0;
    }

    public void put(int id, int date, int state, String label) {
        String note = label == null ? "" : label.trim();
        if (!valid(id, date, state, note)) throw new IllegalArgumentException("Проверьте подпись и сообщение");
        int at = position(id);
        if (at < 0 && entries.size() >= CAPACITY) {
            throw new IllegalArgumentException("В этом чате уже 64 метки. Уберите одну, чтобы добавить новую.");
        }
        Entry entry = new Entry(id, date, state, note);
        if (at < 0) {
            entries.add(0, entry);
            byId.add(~at, entry);
        } else {
            Entry previous = byId.set(at, entry);
            entries.set(entries.indexOf(previous), entry);
            counts[previous.state]--;
        }
        counts[state]++;
    }

    public boolean remove(int id) {
        int at = position(id);
        if (at < 0) return false;
        Entry removed = byId.remove(at);
        entries.remove(removed);
        counts[removed.state]--;
        return true;
    }

    public boolean removeDeleted(Collection<Integer> ids) {
        if (ids == null || ids.isEmpty() || entries.isEmpty()) return false;
        boolean changed = false;
        if (ids instanceof Set<?> && ids.size() > entries.size()) {
            // Huge deletion set: ask about at most CAPACITY local marks.
            for (int i = entries.size() - 1; i >= 0; i--) {
                int id = entries.get(i).id;
                if (ids.contains(id)) changed |= remove(id);
            }
        } else {
            // Non-set batches can be long. Never rescan the whole batch per mark.
            for (Integer id : ids) {
                if (id != null) changed |= remove(id);
                if (entries.isEmpty()) break;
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
