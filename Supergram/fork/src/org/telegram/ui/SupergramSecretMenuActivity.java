package org.telegram.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.R;
import org.telegram.messenger.SupergramSecretDeveloper;
import org.telegram.messenger.SupergramSecretDiagnostics;
import org.telegram.messenger.SupergramSecretExperiments;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.ui.SupergramGlass.accent;
import static org.telegram.ui.SupergramGlass.alpha;
import static org.telegram.ui.SupergramGlass.tile;

/** Optional local tools, only reachable through the intentional multi-tap gesture. */
public final class SupergramSecretMenuActivity extends BaseFragment {
    private static final int BLUE = 0xFF167CF2, PURPLE = 0xFF7351DC, GREEN = 0xFF129C75, TEAL = 0xFF007CBD;
    private LinearLayout list, group;
    private TextView network;

    @Override public View createView(Context context) {
        actionBar.setTitle("Supergram Lab");
        actionBar.setBackButtonDrawable(new SupergramViews.Chevron());
        actionBar.setCastShadows(false);
        actionBar.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        actionBar.setTitleColor(SupergramViews.ink());
        actionBar.setItemsColor(accent(), false);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override public void onItemClick(int id) { if (id == -1) finishFragment(); }
        });
        ScrollView scroll = new ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setFillViewport(true);
        scroll.setPadding(dp(16), 0, dp(16), dp(28));
        scroll.setClipToPadding(false);
        if (SupergramIos.enabled()) scroll.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        else scroll.setBackground(new SupergramGlass.Backdrop());
        list = SupergramViews.column(context);
        scroll.addView(list, new ScrollView.LayoutParams(-1, -2));

        TextView heading = label("Секретное меню", 29, true, false);
        heading.setPadding(dp(2), dp(15), dp(2), dp(4));
        list.addView(heading);
        TextView intro = label("Лаборатория Supergram. Все инструменты работают локально; эксперименты выключены до твоего выбора.", 14, false, true);
        intro.setPadding(dp(2), 0, dp(2), dp(8));
        list.addView(intro);

        section("Эксперименты");
        experiment(R.drawable.msg_folders, BLUE, "Незавершённые дела первыми",
                "В списке Острова; порядок хранения меток не меняется", SupergramSecretExperiments.TODO_FIRST);
        experiment(R.drawable.msg_text_check, PURPLE, "Фразы по алфавиту",
                "Сортирует список быстрых ответов только при показе", SupergramSecretExperiments.ALPHABETIC_PHRASES);

        section("Соединение");
        network = label("Нет снимка", 14, false, false);
        network.setPadding(dp(15), dp(12), dp(15), dp(10));
        network.setTextIsSelectable(true);
        group.addView(network, new LinearLayout.LayoutParams(-1, -2));
        action(R.drawable.msg_settings, TEAL, "Обновить диагностику", "Текущая сеть, VPN, прокси и состояние Telegram", this::refreshNetwork);
        action(R.drawable.msg_text_check, BLUE, "Копировать диагностику", "Только безопасные сведения; ничего не отправляется", () -> copy(network.getText().toString()));

        section("Инструменты разработчика");
        action(R.drawable.msg_settings, PURPLE, "Информация о сборке", "Версия, Android, архитектура и память", () ->
                report("Информация о сборке", SupergramSecretDeveloper.buildReport(getContext())));
        action(R.drawable.msg_text_check, GREEN, "Самопроверка", "Проверка локальных функций без сети и изменения данных", () ->
                report("Самопроверка", SupergramSecretDeveloper.selfTest()));

        section("Пасхалки");
        action(R.drawable.msg_emoji_stickers, PURPLE, "Сюрприз от Plumpy", "Мини-игра и облачный прогноз", () ->
                SupergramSecretEasterEgg.show(this));
        refreshNetwork();
        fragmentView = scroll;
        return fragmentView;
    }

    private TextView label(String text, int size, boolean bold, boolean muted) {
        return SupergramViews.label(getContext(), text, size, muted ? SupergramViews.muted() : SupergramViews.ink(), bold);
    }

    private void section(String title) {
        TextView heading = label(title, 13, true, true);
        heading.setPadding(dp(15), dp(19), dp(12), dp(7));
        if (android.os.Build.VERSION.SDK_INT >= 28) heading.setAccessibilityHeading(true);
        list.addView(heading);
        group = SupergramViews.column(getContext());
        group.setPadding(0, dp(2), 0, dp(2));
        group.setBackground(SupergramIos.enabled() ? tile(15, Theme.getColor(Theme.key_windowBackgroundWhite))
                : SupergramGlass.surface(21, SupergramGlass.level() * 55 / 100));
        list.addView(group, new LinearLayout.LayoutParams(-1, -2));
    }

    private LinearLayout row(int symbol, int color, String title, String detail) {
        if (group.getChildCount() != 0) {
            View line = new View(getContext());
            line.setBackgroundColor(alpha(SupergramViews.ink(), 27));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 1);
            lp.setMarginStart(dp(57));
            group.addView(line, lp);
        }
        LinearLayout row = new LinearLayout(getContext());
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(55));
        row.setPadding(dp(13), dp(7), dp(14), dp(7));
        row.setFocusable(true);
        row.setBackground(SupergramViews.ripple(18));
        ImageView icon = SupergramViews.tileIcon(getContext(), symbol, color);
        LinearLayout.LayoutParams iconBox = new LinearLayout.LayoutParams(dp(31), dp(31));
        iconBox.setMarginEnd(dp(13));
        row.addView(icon, iconBox);
        LinearLayout labels = SupergramViews.column(getContext());
        labels.setPadding(0, dp(3), dp(7), dp(3));
        labels.addView(label(title, 16, false, false));
        TextView description = label(detail, 13, false, true);
        description.setPadding(0, dp(2), 0, 0);
        labels.addView(description);
        row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
        group.addView(row, new LinearLayout.LayoutParams(-1, -2));
        return row;
    }

    private void action(int symbol, int color, String title, String detail, Runnable run) {
        LinearLayout row = row(symbol, color, title, detail);
        TextView arrow = label("›", 25, false, true);
        arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(arrow);
        row.setOnClickListener(v -> run.run());
    }

    private void experiment(int symbol, int color, String title, String detail, int flag) {
        LinearLayout row = row(symbol, color, title, detail);
        SupergramViews.Toggle sw = new SupergramViews.Toggle(getContext());
        sw.setContentDescription(title);
        sw.setChecked(SupergramSecretExperiments.isEnabled(flag));
        sw.setOnClickListener(v -> {
            SupergramSecretExperiments.setEnabled(flag, sw.isChecked());
            sw.setChecked(SupergramSecretExperiments.isEnabled(flag));
        });
        row.addView(sw, new LinearLayout.LayoutParams(dp(52), dp(48)));
        row.setOnClickListener(v -> sw.performClick());
    }

    private void refreshNetwork() {
        if (network != null && getContext() != null)
            network.setText(SupergramSecretDiagnostics.describe(getContext(), getCurrentAccount()));
    }

    private void report(String title, String text) {
        if (getParentActivity() == null) return;
        showDialog(new AlertDialog.Builder(getParentActivity()).setTitle(title).setMessage(text)
                .setNegativeButton("Закрыть", null)
                .setPositiveButton("Копировать", (dialog, which) -> copy(text)).create());
    }

    private void copy(String text) {
        Context context = getContext();
        if (context == null) return;
        ClipboardManager manager = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        if (manager == null) return;
        manager.setPrimaryClip(ClipData.newPlainText("Supergram Lab", text));
        Toast.makeText(context, "Скопировано", Toast.LENGTH_SHORT).show();
    }
}
