package org.telegram.messenger;

import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import static org.junit.Assert.*;

public class SupergramTemplateTest {
    private static final Map<String, String> EMPTY = Collections.emptyMap();
    private static SupergramTemplate.Result render(String text, Map<String,String> values) {
        return new SupergramTemplate(text).fill(values, "27.12.2026", "18:05");
    }
    @Test public void namedFieldsFillAllOccurrencesAndFollowFirstAppearance() {
        SupergramTemplate t = new SupergramTemplate("{{поле:Имя}}: {{поле: Город }} / {{поле:Имя}}");
        assertEquals(Arrays.asList("Имя", "Город"), t.fields());
        Map<String, String> v = new HashMap<>();
        v.put("Имя", "Лея"); v.put("Город", "Москва");
        assertEquals("Лея: Москва / Лея", t.fill(v, "", "").text);
    }
    @Test public void dateTimeAndEmojiCaretUseUtf16() {
        SupergramTemplate.Result r = render("☁️🚀{{дата}} {{время}}{{курсор}}.", EMPTY);
        assertEquals("☁️🚀27.12.2026 18:05.", r.text);
        assertEquals(r.text.indexOf('.' , r.text.indexOf(':')), r.cursor);
    }
    @Test public void unknownEmptyBrokenAndEscapedTokensRemainLiteral() {
        String plain = "{{foo}} {{поле:}} {{поле:a.b}} {{broken";
        assertFalse(new SupergramTemplate(plain).isTemplate());
        assertEquals(plain, render(plain, EMPTY).text);
        assertEquals("{{дата}} 27.12.2026", render("\\{{дата}} {{дата}}", EMPTY).text);
    }
    @Test public void fieldValuesNeverResolveAsCodeOrOtherTokens() {
        assertEquals("{{дата}}$1\\", render("{{поле:x}}", Collections.singletonMap("x", "{{дата}}$1\\")).text);
    }
    @Test public void oversizeAndMissingValuesAreRejected() {
        String v = new String(new char[161]).replace('\0','x');
        assertThrows(IllegalArgumentException.class, () -> render("{{поле:x}}", EMPTY));
        assertThrows(IllegalArgumentException.class, () -> render("{{поле:x}}", Collections.singletonMap("x", "  ")));
        assertThrows(IllegalArgumentException.class, () -> render("{{поле:x}}", Collections.singletonMap("x", v)));
        assertThrows(IllegalArgumentException.class, () -> new SupergramTemplate(new String(new char[1001])));
    }
    @Test public void sixDistinctFieldsAllowedButSeventhRejected() {
        StringBuilder src = new StringBuilder();
        for (int i=0; i<6; i++) src.append("{{поле:").append(i).append("}}");
        assertFalse(new SupergramTemplate(src + "{{поле:1}}").hasTooManyFields());
        SupergramTemplate extra = new SupergramTemplate(src + "{{поле:6}}");
        assertTrue(extra.hasTooManyFields());
        assertThrows(IllegalArgumentException.class, () -> extra.fill(EMPTY,"",""));
    }
    @Test public void outputBoundAndCursorDefaults() {
        StringBuilder s = new StringBuilder();
        for(int i=0; i<26; i++) s.append("{{поле:x}}");
        String v = new String(new char[160]).replace('\0','x');
        assertThrows(IllegalArgumentException.class, () -> render(s.toString(), Collections.singletonMap("x", v)));
        assertEquals(-1, render("обычная фраза", EMPTY).cursor);
        assertEquals("АБ{{курсор}}", render("А{{курсор}}Б{{курсор}}", EMPTY).text);
    }
}
