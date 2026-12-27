package org.telegram.messenger;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Display-only projections: callers still act on the original message id or phrase index. */
public final class SupergramExperimentOrder {
    private SupergramExperimentOrder() {}

    public static List<SupergramIslandBook.Entry> islandRows(List<SupergramIslandBook.Entry> rows, boolean todoFirst) {
        if (!todoFirst || rows.size() < 2) return rows;
        ArrayList<SupergramIslandBook.Entry> result = new ArrayList<>(rows.size());
        for (SupergramIslandBook.Entry row : rows) if (row.state == SupergramIslandBook.TODO) result.add(row);
        for (SupergramIslandBook.Entry row : rows) if (row.state != SupergramIslandBook.TODO) result.add(row);
        return result;
    }

    public static List<Integer> phraseIndexes(List<String> rows, boolean alphabetic) {
        ArrayList<Integer> indexes = new ArrayList<>(rows.size());
        for (int i = 0; i < rows.size(); i++) indexes.add(i);
        if (alphabetic && rows.size() > 1) {
            Collator collator = Collator.getInstance(new Locale("ru"));
            collator.setStrength(Collator.SECONDARY);
            Collections.sort(indexes, (a, b) -> collator.compare(rows.get(a), rows.get(b)));
        }
        return indexes;
    }
}
