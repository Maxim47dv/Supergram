package org.telegram.messenger;

import static org.junit.Assert.*;
import org.junit.Test;

public class SupergramTapGateTest {
    private final SupergramTapGate gate = new SupergramTapGate(SupergramTapGate.GEAR_GAP_MS);

    @Test public void opensOnlyOnTenAndStartsFresh() {
        for (int i = 1; i <= 21; i++) assertEquals(i % 10 == 0, gate.tap(i * 160L));
    }

    @Test public void longerGapStartsNewRun() {
        for (int i = 0; i < 9; i++) assertFalse(gate.tap(i * 100L));
        for (int i = 0; i < 9; i++) assertFalse(gate.tap(1151L + i * 120));
        assertTrue(gate.tap(2231L));
    }

    @Test public void cancellationClearsPendingUnlock() {
        for (int i = 0; i < 9; i++) assertFalse(gate.tap(i * 20L));
        gate.reset();
        assertFalse(gate.tap(185));
    }

    @Test public void backwardTimeCannotFinishOldSequence() {
        for (int i = 0; i < 9; i++) assertFalse(gate.tap(3000L + i));
        assertFalse(gate.tap(1));
    }

    @Test public void headerAllowsSlowerAccessibleCadence() {
        SupergramTapGate h = new SupergramTapGate(SupergramTapGate.HEADER_GAP_MS);
        for (int i = 0; i < 9; i++) assertFalse(h.tap(i * 800L));
        assertTrue(h.tap(7200));
    }
}
