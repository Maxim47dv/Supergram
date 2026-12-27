package org.telegram.messenger;

import java.util.Locale;
import java.util.regex.Pattern;

/** Local, immutable matcher compiled on query edits, never sent to Telegram. */
public final class SupergramSettingsSearch {
    private static final String EN = "`qwertyuiop[]asdfghjkl;'zxcvbnm,.";
    private static final String RU = "ёйцукенгшщзхъфывапролджэячсмитьбю";
    private static final String[] LATIN = {
            "a", "b", "v", "g", "d", "e", "zh", "z", "i", "y", "k", "l", "m", "n", "o", "p",
            "r", "s", "t", "u", "f", "kh", "ts", "ch", "sh", "shch", "", "y", "", "e", "yu", "ya"
    };
    private static final Pattern SPACE = Pattern.compile("[\\p{Z}\\s]+");
    private static final int MAX_QUERY = 256;
    private final String[] words;
    private final String[] switched;
    private final boolean[] latin;
    private final boolean tooLong;

    public SupergramSettingsSearch(String input) {
        String query = input == null ? "" : input.trim();
        tooLong = query.length() > MAX_QUERY;
        String lower = query.isEmpty() || tooLong ? "" : query.toLowerCase(Locale.ROOT);
        words = lower.isEmpty() ? new String[0] : SPACE.split(lower);
        switched = new String[words.length];
        latin = new boolean[words.length];
        for (int i = 0; i < words.length; i++) {
            String token = words[i];
            // Do not let one-character layout/transliteration guesses flood exact matches.
            if (token.length() >= 3) {
                switched[i] = switchKeyboard(token);
                if (switched[i] != null) switched[i] = switched[i].replace('ё', 'е');
                latin[i] = true;
                for (int j = 0; j < token.length(); j++) {
                    char c = token.charAt(j);
                    if (c < 'a' || c > 'z') { latin[i] = false; break; }
                }
            }
            words[i] = token.replace('ё', 'е');
        }
    }

    public boolean matches(String row) {
        if (tooLong) return false;
        if (words.length == 0) return true;
        if (row == null) return false;
        String lower = row.toLowerCase(Locale.ROOT);
        String plain = lower.replace('ё', 'е'), translit = null, translitE = null;
        for (int i = 0; i < words.length; i++) {
            String word = words[i];
            if (plain.contains(word) || (switched[i] != null && plain.contains(switched[i]))) continue;
            if (latin[i]) {
                if (translit == null) translit = latinize(lower);
                if (translit.contains(word)) continue;
                if (!plain.equals(lower)) {
                    if (translitE == null) translitE = latinize(plain);
                    if (translitE.contains(word)) continue;
                }
            }
            return false;
        }
        return true;
    }

    private static String switchKeyboard(String token) {
        boolean fromRussian = RU.indexOf(token.charAt(0)) >= 0;
        String from = fromRussian ? RU : EN;
        String to = fromRussian ? EN : RU;
        StringBuilder result = new StringBuilder(token.length());
        for (int i = 0; i < token.length(); i++) {
            int j = from.indexOf(token.charAt(i));
            if (j < 0) return null;
            result.append(to.charAt(j));
        }
        return result.toString();
    }

    private static String latinize(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= 'а' && c <= 'я') out.append(LATIN[c - 'а']);
            else if (c == 'ё') out.append("yo");
            else out.append(c);
        }
        return out.toString();
    }
}
