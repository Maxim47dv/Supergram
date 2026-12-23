package org.telegram.messenger;

import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;
import static org.junit.Assert.*;
import static org.telegram.messenger.SupergramIslandBook.*;

public class SupergramIslandBookTest {
    private static final int TIME = 1780000000;
    private final SupergramIslandBook book = new SupergramIslandBook(null);

    @Test public void keysAreScopedAndKeepAll64Bits() {
        String key = key(8589934594L, -10003456789L, 7);
        assertNotEquals(key, key(2, -10003456789L, 7));
        assertNotEquals(key, key(8589934594L, 10003456789L, 7));
        assertNotEquals(key, key(8589934594L, -10003456789L, 0));
        assertNotEquals(key(1, 23, 4), key(12, 3, 4));
        assertThrows(IllegalArgumentException.class, () -> key(0, 3, 4));
        assertThrows(IllegalArgumentException.class, () -> key(1, 0, 0));
    }

    @Test public void noteAndTaskSurviveRestartInOrder() {
        book.put(18, TIME, BOOKMARK, "  Глава № 2 📘 ");
        book.put(31, TIME + 1, TODO, "Уточнить \"время\"\nв пятницу");
        SupergramIslandBook reopened = new SupergramIslandBook(book.serialize());
        assertEquals(2, reopened.all().size());
        assertEquals(31, reopened.all().get(0).id);
        assertEquals("Глава № 2 📘", reopened.find(18).note);
        assertEquals(TIME + 1, reopened.find(31).date);
        assertEquals("Уточнить \"время\"\nв пятницу", reopened.find(31).note);
        assertEquals(1, reopened.count(TODO));
        assertEquals(1, reopened.count(BOOKMARK));
    }

    @Test public void completingAndReopeningKeepPosition() {
        book.put(1, TIME, TODO, "Билеты");
        book.put(2, TIME, BOOKMARK, "");
        book.put(1, TIME, DONE, "Билеты");
        assertEquals(2, book.all().size());
        assertEquals(2, book.all().get(0).id);
        assertEquals(0, book.count(TODO));
        assertEquals(1, book.count(DONE));
        book.put(1, TIME, TODO, "Билеты на вечер");
        assertEquals(1, book.count(TODO));
        assertEquals("Билеты на вечер", book.find(1).note);
        assertEquals(0, book.count(DONE));
    }

    @Test public void removalAffectsOnlyRequestedEntries() {
        book.put(1, TIME, BOOKMARK, null);
        book.put(2, TIME, BOOKMARK, null);
        book.put(3, TIME, DONE, null);
        assertFalse(book.removeDeleted(Collections.singletonList(7)));
        assertTrue(book.removeDeleted(Arrays.asList(2, 1, 99)));
        assertEquals(1, book.all().size());
        assertFalse(book.remove(1));
        assertTrue(book.remove(3));
        assertEquals("[]", book.serialize());
    }

    @Test public void badRecordsDoNotHideLaterOnes() {
        assertTrue(new SupergramIslandBook("{").all().isEmpty());
        String raw = "[null,[],[1,2,3,\"\"],[0,2,1,\"\"],[1,2,1,7],[1,2.1,1,\"\"],"
                + "[4294967297,2,1,\"\"],[1,2,1,\"OK\"],[1,2,2,\"duplicate\"],[2,2,0,\"B\"]]";
        SupergramIslandBook parsed = new SupergramIslandBook(raw);
        assertEquals(2, parsed.all().size());
        assertEquals("OK", parsed.find(1).note);
        assertEquals(TODO, parsed.find(1).state);
    }

    @Test public void fullListDoesNotSilentlyLoseOlderMarks() {
        for (int i = 1; i <= CAPACITY; i++) book.put(i, TIME, BOOKMARK, "");
        assertThrows(IllegalArgumentException.class, () -> book.put(100, TIME, TODO, ""));
        book.put(1, TIME, TODO, "Отредактировано");
        assertEquals(CAPACITY, book.all().size());
        assertNotNull(book.find(1));
        assertTrue(book.remove(2));
        book.put(100, TIME, TODO, "");
        assertEquals(CAPACITY, new SupergramIslandBook(book.serialize()).all().size());
    }

    @Test public void malformedUpdateLeavesPriorNoteIntact() {
        book.put(5, TIME, TODO, "ок");
        String tooLong = String.join("", Collections.nCopies(MAX_NOTE + 1, "x"));
        assertThrows(IllegalArgumentException.class, () -> book.put(5, TIME, TODO, tooLong));
        assertThrows(IllegalArgumentException.class, () -> book.put(-2, TIME, TODO, ""));
        assertThrows(IllegalArgumentException.class, () -> book.put(0, TIME, TODO, ""));
        assertThrows(IllegalArgumentException.class, () -> book.put(5, TIME, -1, ""));
        assertEquals("ок", book.find(5).note);
        assertEquals(1, book.all().size());
    }

    @Test public void schemaOnlyStoresReferenceAndLocalMetadata() {
        book.put(73, TIME, BOOKMARK, null);
        assertEquals("[[73,1780000000,0,\"\"]]", book.serialize());
        assertThrows(UnsupportedOperationException.class, () -> book.all().clear());
    }
}
