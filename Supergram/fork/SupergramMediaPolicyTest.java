package org.telegram.messenger;

import static org.junit.Assert.*;
import org.junit.Test;
import static org.telegram.messenger.SupergramMediaPolicy.*;

public class SupergramMediaPolicyTest {
    @Test public void allCombinationsAndUnknownBits() {
        int[] flags = {METERED, POWER_SAVE, STORAGE_LOW};
        for (int enabled = 0; enabled < 8; enabled++) {
            for (int active = 0; active < 8; active++) {
                boolean expected = false;
                for (int flag : flags) expected |= (enabled & flag) != 0 && (active & flag) != 0;
                assertEquals(expected, blocks(enabled, active));
                assertEquals(expected, blocks(enabled | 8, active | 8));
            }
        }
    }
    @Test public void togglesAreIndependentAndIdempotent() {
        int both = with(with(0, POWER_SAVE, true), STORAGE_LOW, true);
        assertEquals(both, with(both, POWER_SAVE, true));
        assertEquals(STORAGE_LOW, with(both, POWER_SAVE, false));
        assertFalse(blocks(STORAGE_LOW, POWER_SAVE));
        assertFalse(validFlag(0));
        assertFalse(validFlag(METERED | POWER_SAVE));
    }
    @Test(expected = IllegalArgumentException.class) public void rejectsUnknownWrite() {
        with(0, 8, true);
    }
    @Test public void resumesWithoutCancellingOrOverridingPresets() {
        for (int mask : new int[]{0, 1, 3, 15}) {
            assertFalse(reconsider(mask, mask, false, false));
            assertFalse(reconsider(mask, mask, false, true));
            assertFalse(reconsider(mask, mask, true, true));
            assertTrue(reconsider(mask, mask, true, false));
            assertTrue(reconsider(mask, mask ^ 1, true, true));
        }
    }
}
