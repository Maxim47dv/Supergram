package org.telegram.messenger;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Process;

import java.util.Collections;

/** On-demand developer tools. Only public app metadata and coarse VM memory totals.
 * No accounts, identifiers, private paths, credentials, logs, network or clipboard access. */
public final class SupergramSecretDeveloper {
    private static final String UNKNOWN = "нет данных";
    private SupergramSecretDeveloper() {}

    @SuppressWarnings("deprecation")
    public static String buildReport(Context context) {
        String version = UNKNOWN;
        long code = -1;
        String debuggable = UNKNOWN;
        if (context != null) {
            try {
                PackageInfo info = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
                version = safeVersion(info.versionName);
                code = Build.VERSION.SDK_INT >= 28 ? info.getLongVersionCode() : info.versionCode;
                if (info.applicationInfo != null) {
                    debuggable = (info.applicationInfo.flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0 ? "да" : "нет";
                }
            } catch (PackageManager.NameNotFoundException | RuntimeException ignored) {
                // A restricted PackageManager must not prevent the remaining checks.
            }
        }
        Runtime vm = Runtime.getRuntime();
        long allocated = vm.totalMemory(), free = vm.freeMemory();
        String abi = Build.SUPPORTED_ABIS != null && Build.SUPPORTED_ABIS.length > 0
                ? safeAbi(Build.SUPPORTED_ABIS[0]) : UNKNOWN;
        return "Supergram • сведения о сборке"
                + "\nВерсия: " + version
                + "\nКод сборки: " + (code < 0 ? UNKNOWN : Long.toString(code))
                + "\nОтладочная сборка: " + debuggable
                + "\nAndroid API: " + Build.VERSION.SDK_INT
                + "\nОсновная ABI устройства: " + abi
                + "\nРазрядность процесса: " + (Process.is64Bit() ? "64" : "32") + " бит"
                + "\nКуча Java, занято / лимит: " + memoryMiB(Math.max(0L, allocated - free))
                + " / " + memoryMiB(vm.maxMemory());
    }

    static String safeVersion(String version) {
        return version != null && version.matches("[0-9][A-Za-z0-9 .()_+-]{0,62}") ? version : UNKNOWN;
    }
    static String safeAbi(String abi) {
        if ("arm64-v8a".equals(abi) || "armeabi-v7a".equals(abi) || "armeabi".equals(abi)
                || "x86_64".equals(abi) || "x86".equals(abi) || "riscv64".equals(abi)) return abi;
        return UNKNOWN;
    }
    static String memoryMiB(long bytes) {
        return bytes < 0 ? UNKNOWN : Long.toString(bytes / (1024L * 1024L)) + " МиБ";
    }

    /** Exercise real local algorithms with synthetic data; never examines user state. */
    public static String selfTest() {
        String[] cases = {"Поиск со сменой раскладки", "Подстановка поля и курсора",
                "Правила автозагрузки", "Очистка кэша переводчика"};
        StringBuilder lines = new StringBuilder();
        int passed = 0;
        for (int i = 0; i < cases.length; i++) {
            boolean ok;
            try {
                ok = runCase(i);
            } catch (RuntimeException ignored) {
                ok = false; // Never include exception text in a shareable report.
            }
            if (ok) passed++;
            lines.append('\n').append(ok ? "✓ " : "✗ ").append(cases[i]);
        }
        return "Локальные проверки: " + passed + " из " + cases.length + lines;
    }

    private static boolean runCase(int which) {
        switch (which) {
            case 0:
                return new SupergramSettingsSearch("gthtdjl").matches("Перевод");
            case 1:
                SupergramTemplate.Result sample = new SupergramTemplate("{{поле:X}}{{курсор}}!")
                        .fill(Collections.singletonMap("X", "Тест"), "", "");
                return "Тест!".equals(sample.text) && sample.cursor == 4;
            case 2:
                return SupergramMediaPolicy.blocks(SupergramMediaPolicy.METERED, SupergramMediaPolicy.METERED)
                        && !SupergramMediaPolicy.blocks(0, SupergramMediaPolicy.METERED);
            case 3:
                SupergramTranslationSession mock = new SupergramTranslationSession();
                mock.remember("A", "B");
                boolean stored = "B".equals(mock.find("A"));
                mock.clear();
                return stored && mock.find("A") == null;
            default:
                return false;
        }
    }
}
