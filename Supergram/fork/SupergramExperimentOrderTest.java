package org.telegram.messenger;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.telegram.messenger.SupergramIslandBook.*;

public class SupergramExperimentOrderTest {
    @Test public void stableTaskPartitionLeavesOriginalUntouched() {
        SupergramIslandBook book = new SupergramIslandBook(null);
        book.put(1, 21, TODO, "A"); book.put(2, 22, DONE, "B");
        book.put(3, 23, TODO, "C"); book.put(4, 24, BOOKMARK, "D");
        String before = book.serialize();
        List<Entry> grouped = SupergramExperimentOrder.islandRows(book.all(), true);
        assertEquals(3, grouped.get(0).id); assertEquals(1, grouped.get(1).id);
        assertEquals(4, grouped.get(2).id); assertEquals(2, grouped.get(3).id);
        assertEquals(before, book.serialize());
        assertSame(book.all(), SupergramExperimentOrder.islandRows(book.all(), false));
    }

    @Test public void indexesGoBackToOriginalPhraseForEditDeleteOrInsert() {
        List<String> rows = Arrays.asList("Яблоко", "банан", "Арбуз", "Банан");
        assertEquals(Arrays.asList(2, 1, 3, 0), SupergramExperimentOrder.phraseIndexes(rows, true));
        assertEquals(Arrays.asList(0, 1, 2, 3), SupergramExperimentOrder.phraseIndexes(rows, false));
        assertEquals(Arrays.asList("Яблоко", "банан", "Арбуз", "Банан"), rows);
    }

    @Test public void noRowsOrOneRowAlwaysValid() {
        assertTrue(SupergramExperimentOrder.islandRows(Collections.emptyList(), true).isEmpty());
        assertTrue(SupergramExperimentOrder.phraseIndexes(Collections.emptyList(), true).isEmpty());
        assertEquals(Collections.singletonList(0), SupergramExperimentOrder.phraseIndexes(
                Collections.singletonList("Привет"), true));
    }
}
