package org.telegram.messenger;

import org.junit.Test;
import static org.junit.Assert.*;

public class SupergramSecretDeveloperTest {
    @Test public void metadataResistsMultilineInjection() {
        assertEquals("13.2.1-Supergram-0.20", SupergramSecretDeveloper.safeVersion("13.2.1-Supergram-0.20"));
        assertEquals("нет данных", SupergramSecretDeveloper.safeVersion("1.2\nAPI: false"));
        assertEquals("нет данных", SupergramSecretDeveloper.safeVersion(null));
    }
    @Test public void abiIsAllowlisted() {
        assertEquals("arm64-v8a", SupergramSecretDeveloper.safeAbi("arm64-v8a"));
        assertEquals("нет данных", SupergramSecretDeveloper.safeAbi("/unwanted/path"));
        assertEquals("нет данных", SupergramSecretDeveloper.safeAbi(null));
    }
    @Test public void coarseMemoryTotalsAreNonNegativeAndUseLongs() {
        assertEquals("нет данных", SupergramSecretDeveloper.memoryMiB(-1));
        assertEquals("0 МиБ", SupergramSecretDeveloper.memoryMiB(99));
        assertEquals("4096 МиБ", SupergramSecretDeveloper.memoryMiB(4L << 30));
    }
    @Test public void selfTestIsLocalRepeatableAndReportsRealChecks() {
        String first = SupergramSecretDeveloper.selfTest();
        assertTrue(first.startsWith("Локальные проверки: 4 из 4"));
        assertEquals(5, first.split("\n").length);
        assertFalse(first.contains("✗"));
        assertEquals(first, SupergramSecretDeveloper.selfTest());
    }
}
