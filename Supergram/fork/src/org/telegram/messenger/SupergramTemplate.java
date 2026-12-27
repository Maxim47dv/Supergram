package org.telegram.messenger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Explicit, local-only snippet expansion. Names are opaque, not scripts or lookups. */
public final class SupergramTemplate {
    public static final int MAX_FIELDS = 6;
    public static final int MAX_VALUE = 160;
    public static final int MAX_OUTPUT = 4096;
    private static final int TEXT = 0, FIELD = 1, DATE = 2, TIME = 3, CURSOR = 4;

    private static final class Part {
        final int kind;
        final String value;
        Part(int kind, String value) { this.kind = kind; this.value = value; }
    }

    public static final class Result {
        public final String text;
        /** UTF-16 insertion offset, or -1 when there is no explicit cursor marker. */
        public final int cursor;
        Result(String text, int cursor) { this.text = text; this.cursor = cursor; }
    }

    private final List<Part> parts = new ArrayList<>();
    private final List<String> fields = new ArrayList<>();
    private boolean templated, tooMany;

    private static boolean validName(String name) {
        if (name.isEmpty() || name.length() > 32) return false;
        for (int i = 0; i < name.length();) {
            int cp = name.codePointAt(i);
            if (!Character.isLetterOrDigit(cp) && cp != ' ' && cp != '-' && cp != '_') return false;
            i += Character.charCount(cp);
        }
        return true;
    }

    public SupergramTemplate(String source) {
        // Input is a bounded saved phrase. Reject malformed external callers too.
        if (source == null || source.length() > SupergramPhraseBook.MAX_LENGTH) {
            throw new IllegalArgumentException("Слишком длинный шаблон");
        }
        StringBuilder literal = new StringBuilder();
        boolean hasCursor = false;
        for (int i = 0; i < source.length();) {
            if (source.startsWith("\\{{", i)) {
                literal.append("{{");
                i += 3;
                continue;
            }
            if (!source.startsWith("{{", i)) { literal.append(source.charAt(i++)); continue; }
            int end = source.indexOf("}}", i + 2);
            if (end < 0) { literal.append(source, i, source.length()); break; }
            String raw = source.substring(i + 2, end);
            String name = raw.startsWith("поле:") ? raw.substring(5).trim() : "";
            int kind = "дата".equals(raw) ? DATE : "время".equals(raw) ? TIME
                    : "курсор".equals(raw) && !hasCursor ? CURSOR : validName(name) ? FIELD : TEXT;
            if (kind == TEXT) {
                literal.append(source, i, end + 2);
            } else {
                templated = true;
                if (literal.length() != 0) { parts.add(new Part(TEXT, literal.toString())); literal.setLength(0); }
                if (kind == FIELD && !fields.contains(name)) {
                    if (fields.size() == MAX_FIELDS) tooMany = true;
                    else fields.add(name);
                }
                if (kind == CURSOR) hasCursor = true;
                parts.add(new Part(kind, name));
            }
            i = end + 2;
        }
        if (literal.length() != 0) parts.add(new Part(TEXT, literal.toString()));
    }

    public boolean isTemplate() { return templated; }
    public boolean hasTooManyFields() { return tooMany; }
    public List<String> fields() { return Collections.unmodifiableList(fields); }

    public Result fill(Map<String, String> values, String date, String time) {
        if (tooMany) throw new IllegalArgumentException("В шаблоне может быть до 6 разных полей");
        StringBuilder text = new StringBuilder();
        int cursor = -1;
        for (Part part : parts) {
            switch (part.kind) {
                case CURSOR: cursor = text.length(); break;
                case DATE: text.append(date); break;
                case TIME: text.append(time); break;
                case FIELD:
                    String value = values.get(part.value);
                    if (value == null || value.trim().isEmpty() || value.length() > MAX_VALUE) {
                        throw new IllegalArgumentException("Заполните поле: " + part.value);
                    }
                    text.append(value); break;
                default: text.append(part.value);
            }
            if (text.length() > MAX_OUTPUT) throw new IllegalArgumentException("Результат длиннее 4096 символов");
        }
        return new Result(text.toString(), cursor);
    }
}
