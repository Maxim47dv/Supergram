package org.telegram.messenger;

import org.junit.Test;
import static org.junit.Assert.*;

public class SupergramRoundFrameTest {
    @Test public void freeAccountsUseLocalEncodingEvenWithEffectsDisabled() {
        for (boolean premium : new boolean[]{false, true}) {
            for (boolean enabled : new boolean[]{false, true}) {
                assertFalse(SupergramRoundFrame.useLocalEffects(true, premium, enabled));
                assertEquals(!premium || !enabled, SupergramRoundFrame.useLocalEffects(false, premium, enabled));
            }
        }
    }

    @Test public void dragAndSpringStayInsideStandardCircle() {
        for (int x = -10; x <= 110; x += 5) {
            for (int y = -10; y <= 110; y += 5) {
                for (float radius : new float[]{.02f, .18f, .20f}) {
                    float cx = x / 100f, cy = y / 100f;
                    float scale = SupergramRoundFrame.fit(cx, cy, radius);
                    double distance = Math.hypot(cx - .5f, cy - .5f);
                    assertTrue(distance * scale + radius <= .490001);
                    if (distance + radius < .49) assertEquals(1f, scale, 0f);
                }
            }
        }
    }
}
