package org.telegram.messenger;

import org.junit.Test;
import static org.junit.Assert.*;

public class SupergramBrandingTest {
    @Test public void replacesLegacyBrandNameInHeader() {
        for (String old : new String[]{"Telegram", "telegram", " Telegram ", "Telegram Beta", "Телеграм"}) {
            assertEquals("Supergram", SupergramBranding.headerTitle(old));
        }
    }

    @Test public void keepsDotsForConnectionAnimation() {
        assertEquals("Supergram...", SupergramBranding.headerTitle("Telegram..."));
        assertEquals("Supergram…", SupergramBranding.headerTitle("Telegram…"));
    }

    @Test public void keepsStatusTitlesAndFormatting() {
        for (String value : new String[]{"Connecting...", "Соединение…", "Обновление…", "My Story", "3 stories", "Supergram", "Telegram service"}) {
            StringBuilder title = new StringBuilder(value);
            assertSame(title, SupergramBranding.headerTitle(title));
        }
        assertNull(SupergramBranding.headerTitle(null));
    }
}
