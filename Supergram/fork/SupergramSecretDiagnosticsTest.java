package org.telegram.messenger;

import org.junit.Test;
import static org.junit.Assert.*;
import static org.telegram.messenger.SupergramSecretDiagnostics.*;

public class SupergramSecretDiagnosticsTest {
    @Test public void showsCombinedTransportsWithoutInventingUnderlyingNetwork() {
        assertTrue(network(WIFI | VPN, true, true, false).startsWith("Сеть: Wi-Fi + VPN\n"));
        assertTrue(network(VPN, true, true, true).startsWith("Сеть: VPN\n"));
        assertTrue(network(0, true, false, false).startsWith("Сеть: другой транспорт\n"));
    }

    @Test public void privateLanAndUnvalidatedInternetAreDistinct() {
        assertTrue(network(ETHERNET, false, false, false).contains("не заявлен сетью"));
        assertTrue(network(WIFI, true, false, false).contains("доступ не подтверждён"));
        assertTrue(network(MOBILE, true, true, true).contains("доступ подтверждён"));
    }

    @Test public void meteringAndVpnAreIndependent() {
        assertTrue(network(MOBILE, true, true, true).endsWith("Лимитная сеть: да\nVPN для приложения: нет"));
        assertTrue(network(VPN, true, true, false).endsWith("Лимитная сеть: нет\nVPN для приложения: да"));
    }

    @Test public void allPinnedTelegramStatesAreMappedIncludingIdleUnknown() {
        assertEquals("устанавливается соединение", telegram(1));
        assertEquals("ожидание сети", telegram(2));
        assertEquals("подключён", telegram(3));
        assertEquals("подключение к прокси", telegram(4));
        assertEquals("обновление данных", telegram(5));
        assertEquals("нет данных", telegram(-1));
    }
}
