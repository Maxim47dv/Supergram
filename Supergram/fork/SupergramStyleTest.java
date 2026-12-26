package org.telegram.messenger;

import org.junit.Test;
import static org.junit.Assert.*;
import static org.telegram.messenger.SupergramStyle.*;

public class SupergramStyleTest {
    private double channel(int c) {
        double n = (c & 255) / 255.0;
        return n <= 0.04045 ? n / 12.92 : Math.pow((n + 0.055) / 1.055, 2.4);
    }

    private double luminance(int color) {
        return 0.2126 * channel(color >> 16) + 0.7152 * channel(color >> 8) + 0.0722 * channel(color);
    }

    private void readable(int fg, int bg) {
        double a = luminance(fg), b = luminance(bg);
        assertTrue((Math.max(a,b) + 0.05) / (Math.min(a,b) + 0.05) >= 4.5);
    }

    @Test public void contrastOnPaperSearchAndBadges() {
        for (int light : new int[]{0xFFFFFFFF, 0xFFF2F2F7, 0xFFE9E9EF}) readable(LIGHT_SECONDARY, light);
        for (int dark : new int[]{0xFF000000, 0xFF1C1C1E, 0xFF2C2C2E}) readable(DARK_SECONDARY, dark);
        readable(0xFFFFFFFF, FILL);
        readable(0xFFFFFFFF, BADGE);
    }

    @Test public void buttonFitsNarrowWindowsAndTablets() {
        for (int density = 1; density <= 4; density++) {
            for (int window : new int[]{240, 280, 320, 360, 390, 600, 1024}) {
                int available = (window - 32) * density;
                int width = welcomeWidth(available, 360 * density);
                assertTrue(width <= available);
                assertEquals(Math.min(window - 32, 360) * density, width);
            }
        }
    }

    @Test public void toolbarLabelsGrowWithinTheirSlots() {
        assertEquals(11, scaled(0.85f, 11, 13), 0.001f);
        assertEquals(12.1f, scaled(1.1f, 11, 13), 0.001f);
        assertEquals(13, scaled(2f, 11, 13), 0.001f);
    }
}
