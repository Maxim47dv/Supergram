package org.telegram.messenger;

import org.junit.Test;
import static org.junit.Assert.*;

public class SupergramSettingsSearchTest {
    private static boolean finds(String query, String row) {
        return new SupergramSettingsSearch(query).matches(row);
    }

    @Test public void supportsRussianAndEnglishKeyboardMixups() {
        assertTrue(finds("gthtdjl", "Языки перевода"));
        assertTrue(finds("шщы", "Стиль iOS"));
        assertTrue(finds("yfcnhjqrb", "Настройки"));
    }

    @Test public void supportsLatinSpellingAndMultiwordAnd() {
        String row = "Чаты · Остров чата · Счётчик и отметки";
        assertTrue(finds("ChAtY ostrov", row));
        assertTrue(finds("jcn chaty", row)); // one layout error and one transliterated token
        assertTrue(finds("остров chaty", row));
        assertFalse(finds("ostrov камера", row));
        assertFalse(finds("камера ostrov", row));
    }

    @Test public void supportsComplexSoundsSignsAndUppercaseYo() {
        assertTrue(finds("myagkiy", "мягкий знак"));
        assertTrue(finds("shchuka", "Щука"));
        assertTrue(finds("syomka", "Съёмка"));
        assertTrue(finds("СЧЕТЧИК", "Счётчик"));
        assertTrue(finds("semka", "Съёмка"));
        assertTrue(finds("YF", "yf")); // still allows two-character exact matches
        assertFalse(finds("ys", "ныть"));
    }

    @Test public void preservesBlankSubstringPunctuationAndAliases() {
        assertTrue(finds("", null));
        assertTrue(finds("Вид", "видимость"));
        assertTrue(finds("wi-fi", "Только по Wi-Fi"));
        assertFalse(finds("wifi", "расход батареи"));
        assertFalse(finds("___", "Стиль iOS"));
        assertTrue(finds("iphone", "Стиль iOS айфон iphone"));
        assertTrue(finds("чат\u00A0остров", "Остров чата"));
        assertFalse(finds("😀", "эмодзи"));
    }

    @Test public void boundsWorkOnAccidentalHugePastes() {
        String query = new String(new char[5000]).replace('\0', 'a');
        assertFalse(finds(query, query));
    }
}
