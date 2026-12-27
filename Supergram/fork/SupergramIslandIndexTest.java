package org.telegram.messenger;

import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;
import static org.telegram.messenger.SupergramIslandBook.*;

public class SupergramIslandIndexTest {
    private static String repeat(String s, int n) { return String.join("", Collections.nCopies(n, s)); }

    @Test public void mixedMutationsKeepOrderIndexAndCountsInSync() {
        Random r = new Random(732104);
        SupergramIslandBook b = new SupergramIslandBook(null);
        LinkedHashMap<Integer,Integer> ref = new LinkedHashMap<>();
        for (int i = 0; i < 3000; i++) {
            int id = Integer.MAX_VALUE - r.nextInt(80);
            int state = r.nextInt(3);
            switch (r.nextInt(5)) {
                case 0:
                    assertEquals(ref.remove(id) != null, b.remove(id));
                    break;
                case 1:
                    List<Integer> batch = Arrays.asList(null, id, id, id - 1, id - 2);
                    boolean changed = false;
                    for (Integer v : batch) changed |= ref.remove(v) != null;
                    assertEquals(changed, b.removeDeleted(batch));
                    break;
                default:
                    if (ref.containsKey(id) || ref.size() < CAPACITY) {
                        ref.put(id, state);
                        b.put(id, 123, state, "метка");
                    }
            }
            if ((i % 127) == 0) b = new SupergramIslandBook(b.serialize());
            ArrayList<Integer> ids = new ArrayList<>(ref.keySet());
            Collections.reverse(ids);
            assertEquals(ids.size(), b.all().size());
            int[] counts = new int[3];
            for (int j = 0; j < ids.size(); j++) {
                int key = ids.get(j);
                assertEquals(key, b.all().get(j).id);
                assertSame(b.all().get(j), b.find(key));
                assertEquals((int) ref.get(key), b.find(key).state);
                counts[b.find(key).state]++;
            }
            for (int k = 0; k < 3; k++) assertEquals(counts[k], b.count(k));
            assertNull(b.find(Integer.MIN_VALUE));
            assertEquals(0, b.count(-1));
        }
    }

    @Test public void batchDoesNotRescanLongListForEveryMark() {
        SupergramIslandBook b = new SupergramIslandBook(null);
        for (int i=1; i<=64; i++) b.put(i, 123, TODO, "");
        ArrayList<Integer> list = new ArrayList<Integer>() {
            private static final long serialVersionUID = 1L;
            public boolean contains(Object id) { throw new AssertionError("do not rescan this list"); }
        };
        for (int i=0;i<20000;i++) list.add(i + 1000);
        list.add(10);
        list.add(4);
        assertTrue(b.removeDeleted(list));
        assertEquals(62, b.count(TODO));
        assertNull(b.find(4));
        assertNull(b.find(10));
    }

    @Test public void largeSetOnlyProbesTrackedIds() {
        SupergramIslandBook b = new SupergramIslandBook(null);
        b.put(10, 12, TODO, "one");
        b.put(11, 13, DONE, "two");
        Set<Integer> batch = new HashSet<Integer>() {
            private static final long serialVersionUID = 1L;
            public Iterator<Integer> iterator() { throw new AssertionError("do not traverse a large set"); }
        };
        for (int i=1000; i<2000;i++) batch.add(i);
        batch.add(10);
        assertTrue(b.removeDeleted(batch));
        assertEquals(0, b.count(TODO));
        assertEquals(1, b.count(DONE));
        assertFalse(b.removeDeleted(batch));
        assertFalse(b.removeDeleted(null));
    }

    @Test public void fullCapacityMaxEscapesStillRoundTrip() {
        SupergramIslandBook b = new SupergramIslandBook(null);
        String label = "X" + repeat("\u0001", 158) + "Y";
        for (int i=0;i<CAPACITY;i++) b.put(Integer.MAX_VALUE-i, Integer.MAX_VALUE, TODO, label);
        String raw = b.serialize();
        SupergramIslandBook rebuilt = new SupergramIslandBook(raw);
        assertEquals(CAPACITY, rebuilt.count(TODO));
        assertEquals(raw, rebuilt.serialize());
        assertEquals(label, rebuilt.find(Integer.MAX_VALUE).note);
    }

    @Test public void depthGuardIgnoresPunctuationInQuotedLabels() {
        SupergramIslandBook b = new SupergramIslandBook(null);
        String label = "путь / # [ ' " + repeat("[{", 40) + "\\\"";
        b.put(44, 100, DONE, label);
        assertEquals(label, new SupergramIslandBook(b.serialize()).find(44).note);
        assertTrue(new SupergramIslandBook(repeat("[", 5000) + repeat("]", 5000)).all().isEmpty());
        assertTrue(new SupergramIslandBook("[" + repeat(" ", 140000) + "]").all().isEmpty());
    }
}
