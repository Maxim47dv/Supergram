package org.telegram.messenger;

import org.junit.Test;
import java.util.Arrays;

import static org.junit.Assert.*;

public class SupergramPhraseBookTest {
    @Test public void multilineAndEmojiSurviveEditingAndReopening() {
        SupergramPhraseBook book = new SupergramPhraseBook("[]");
        book.put(-1, "Раз");
        book.put(-1, " Привет 👋\nДо завтра! ");
        book.put(0, "Два");
        book.moveToTop(1);
        assertEquals(Arrays.asList("Привет 👋\nДо завтра!", "Два"),
                new SupergramPhraseBook(book.serialize()).entries());
    }

    @Test public void emptyBookStaysEmpty() {
        SupergramPhraseBook book = new SupergramPhraseBook(null);
        assertFalse(book.entries().isEmpty());
        while (!book.entries().isEmpty()) book.remove(0);
        assertTrue(new SupergramPhraseBook(book.serialize()).entries().isEmpty());
    }

    @Test public void invalidEntriesAreIgnored() {
        assertTrue(new SupergramPhraseBook("{").entries().isEmpty());
        SupergramPhraseBook book = new SupergramPhraseBook("[null,1,false,\"   \",\"test\",\"test\"]");
        assertEquals(Arrays.asList("test"), book.entries());
    }

    @Test public void duplicateCannotOverwriteExistingReply() {
        SupergramPhraseBook book = new SupergramPhraseBook("[\"alpha\",\"beta\"]");
        assertThrows(IllegalArgumentException.class, () -> book.put(1, " alpha "));
        assertEquals(Arrays.asList("alpha", "beta"), book.entries());
    }

    @Test public void allowsEditingAtCapacity() {
        SupergramPhraseBook book = new SupergramPhraseBook("[]");
        for (int i = 0; i < SupergramPhraseBook.CAPACITY; i++) book.put(-1, "test " + i);
        assertThrows(IllegalArgumentException.class, () -> book.put(-1, "too many"));
        book.put(0, "updated");
        assertEquals("updated", book.entries().get(0));
    }

    @Test public void badLengthCannotClearAReply() {
        SupergramPhraseBook book = new SupergramPhraseBook("[\"keep\"]");
        assertThrows(IllegalArgumentException.class, () -> book.put(0, "\n  "));
        String tooLong = new String(new char[SupergramPhraseBook.MAX_LENGTH + 1]).replace('\0', 'x');
        assertThrows(IllegalArgumentException.class, () -> book.put(0, tooLong));
        assertEquals("keep", book.entries().get(0));
    }
}
