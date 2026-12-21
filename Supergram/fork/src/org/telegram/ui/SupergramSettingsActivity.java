package org.telegram.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.SupergramExtras;
import org.telegram.messenger.SupergramPlugins;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.ui.SupergramGlass.accent;
import static org.telegram.ui.SupergramGlass.alpha;
import static org.telegram.ui.SupergramGlass.tile;

public final class SupergramSettingsActivity extends BaseFragment {
    private static final int IMPORT_RULE = 19091;
    private static final int EXPORT_RULE = 19092;
    private static final String[] TABS = {"Вид", "Чаты", "Медиа", "Плагины"};
    private LinearLayout tabs, list, group;
    private ScrollView scroll;
    private int tab;
    private String exporting;

    @Override public View createView(Context context) {
        actionBar.setTitle("Supergram 0.13");
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override public void onItemClick(int id) {
                if (id == -1) finishFragment();
            }
        });
        LinearLayout root = column();
        root.setBackground(new SupergramGlass.Backdrop());
        HorizontalScrollView bar = new HorizontalScrollView(context);
        bar.setHorizontalScrollBarEnabled(false);
        bar.setFillViewport(true);
        bar.setPadding(dp(14), dp(12), dp(14), dp(8));
        tabs = new LinearLayout(context);
        tabs.setPadding(dp(4), dp(4), dp(4), dp(4));
        bar.addView(tabs, new ViewGroup.LayoutParams(-1, -2));
        root.addView(bar, new LinearLayout.LayoutParams(-1, -2));
        scroll = new ScrollView(context);
        scroll.setClipToPadding(false);
        scroll.setPadding(dp(14), dp(4), dp(14), dp(38));
        list = column();
        scroll.addView(list, new ScrollView.LayoutParams(-1, -2));
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        fragmentView = root;
        SupergramPlugins.seed();
        render();
        return root;
    }

    private LinearLayout column() {
        LinearLayout layout = new LinearLayout(getContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    private int foreground() { return Theme.getColor(Theme.key_windowBackgroundWhiteBlackText); }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView view = new TextView(getContext());
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        if (bold) view.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return view;
    }

    private void render() {
        if (list == null || getContext() == null) return;
        actionBar.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        actionBar.setTitleColor(foreground());
        actionBar.setItemsColor(accent(), false);
        fragmentView.invalidate();
        int oldY = scroll.getScrollY();
        tabs.removeAllViews();
        tabs.setBackground(SupergramGlass.surface(26, 50));
        for (int i = 0; i < TABS.length; i++) {
            int index = i;
            TextView button = label(TABS[i], 14, tab == i ? accent() : foreground(), tab == i);
            button.setGravity(Gravity.CENTER);
            button.setPadding(dp(12), dp(8), dp(12), dp(8));
            button.setMinHeight(dp(44));
            button.setSelected(tab == i);
            button.setBackground(tile(23, tab == i ? alpha(accent(), 35) : Color.TRANSPARENT));
            button.setOnClickListener(v -> {
                if (tab == index) return;
                tab = index;
                scroll.scrollTo(0, 0);
                render();
            });
            tabs.addView(button, new LinearLayout.LayoutParams(-2, -2, 1));
        }
        list.removeAllViews();
        switch (tab) {
            case 0: appearance(); break;
            case 1: chats(); break;
            case 2: media(); break;
            case 3: plugins(); break;
        }
        scroll.post(() -> {
            if (scroll != null) scroll.scrollTo(0, oldY);
        });
    }

    private void section(String title) {
        TextView heading = label(title, 14, accent(), true);
        heading.setPadding(dp(12), dp(17), dp(12), dp(7));
        list.addView(heading);
        group = column();
        group.setPadding(0, dp(4), 0, dp(4));
        group.setBackground(SupergramGlass.surface(23, SupergramGlass.level() * 65 / 100));
        list.addView(group, new LinearLayout.LayoutParams(-1, -2));
    }

    private void note(String text) {
        TextView description = label(text, 13, alpha(foreground(), 195), false);
        description.setPadding(dp(14), dp(9), dp(14), dp(6));
        list.addView(description);
    }

    private LinearLayout item(String title, String detail) {
        if (group.getChildCount() != 0) {
            View line = new View(getContext());
            line.setBackgroundColor(alpha(foreground(), 22));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 1);
            lp.setMargins(dp(16), 0, dp(16), 0);
            group.addView(line, lp);
        }
        LinearLayout row = new LinearLayout(getContext());
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(58));
        row.setPadding(dp(16), dp(11), dp(16), dp(11));
        row.setFocusable(true);
        row.setBackground(new RippleDrawable(ColorStateList.valueOf(alpha(accent(), 36)), null, tile(19, Color.WHITE)));
        LinearLayout labels = column();
        labels.addView(label(title, 16, foreground(), false));
        if (detail != null && !detail.isEmpty()) {
            TextView description = label(detail, 13, alpha(foreground(), 177), false);
            description.setPadding(0, dp(3), dp(8), 0);
            labels.addView(description);
        }
        row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
        group.addView(row, new LinearLayout.LayoutParams(-1, -2));
        return row;
    }

    private void row(String title, String detail, Runnable click) {
        LinearLayout row = item(title, detail);
        TextView arrow = label("›", 25, accent(), false);
        arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(arrow);
        row.setOnClickListener(v -> click.run());
    }

    private void toggle(String title, String detail, BooleanSupplier get, Consumer<Boolean> change) {
        LinearLayout row = item(title, detail);
        Switch sw = new Switch(getContext());
        int[][] states = {{android.R.attr.state_checked}, {}};
        sw.setThumbTintList(new ColorStateList(states, new int[] {accent(), Theme.isCurrentThemeDark() ? 0xFFB5BFCE : Color.WHITE}));
        sw.setTrackTintList(new ColorStateList(states, new int[] {alpha(accent(), 95), alpha(foreground(), 54)}));
        sw.setContentDescription(title);
        sw.setMinimumHeight(dp(48));
        sw.setChecked(get.getAsBoolean());
        sw.setOnClickListener(v -> {
            change.accept(sw.isChecked());
            sw.setChecked(get.getAsBoolean());
        });
        row.addView(sw);
        row.setOnClickListener(v -> sw.performClick());
    }

    private void ruleToggle(String title, String detail, String key) {
        toggle(title, detail, () -> SupergramPlugins.option(key), value -> SupergramPlugins.option(key, value));
    }

    private void appearance() {
        addPreview();
        section("Стеклянный интерфейс");
        toggle("Прозрачные панели", "Список чатов, сообщения и панели управления", SupergramGlass::enabled, value -> {
            SupergramGlass.setEnabled(value);
            render();
        });
        if (SupergramGlass.enabled()) {
            LinearLayout line = new LinearLayout(getContext());
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.setPadding(dp(16), dp(8), dp(16), 0);
            line.addView(label("Прозрачность", 16, foreground(), false), new LinearLayout.LayoutParams(0, -2, 1));
            TextView percent = label(SupergramGlass.level() + "%", 15, accent(), true);
            line.addView(percent);
            group.addView(line);
            LinearLayout controls = group;
            SeekBar slider = new SeekBar(getContext());
            slider.setMax(100);
            slider.setContentDescription("Прозрачность панелей");
            slider.setProgressTintList(ColorStateList.valueOf(accent()));
            slider.setThumbTintList(ColorStateList.valueOf(accent()));
            slider.setProgress(SupergramGlass.level());
            slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                    if (!fromUser) return;
                    percent.setText(value + "%");
                    updatePreview(value);
                    if (!bar.isPressed()) SupergramGlass.setLevel(value);
                }
                @Override public void onStartTrackingTouch(SeekBar bar) {}
                @Override public void onStopTrackingTouch(SeekBar bar) {
                    SupergramGlass.setLevel(bar.getProgress());
                    controls.setBackground(SupergramGlass.surface(23, bar.getProgress() * 65 / 100));
                }
            });
            group.addView(slider, new LinearLayout.LayoutParams(-1, dp(48)));
            LinearLayout swatches = new LinearLayout(getContext());
            swatches.setPadding(dp(8), 0, dp(8), dp(10));
            for (int i = 0; i < SupergramGlass.NAMES.length; i++) {
                int index = i;
                boolean selected = i == SupergramGlass.palette();
                LinearLayout option = column();
                option.setGravity(Gravity.CENTER);
                option.setContentDescription(SupergramGlass.NAMES[i]);
                option.setSelected(selected);
                option.setPadding(0, dp(6), 0, dp(6));
                TextView dot = label(selected ? "✓" : "", 20, Color.WHITE, true);
                dot.setGravity(Gravity.CENTER);
                dot.setShadowLayer(dp(2), 0, 1, 0xA0000000);
                GradientDrawable fill = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                        new int[] {SupergramGlass.swatch(i), SupergramGlass.secondary(i)});
                fill.setShape(GradientDrawable.OVAL);
                dot.setBackground(fill);
                option.addView(dot, new LinearLayout.LayoutParams(dp(35), dp(35)));
                TextView name = label(SupergramGlass.NAMES[i], 12, selected ? accent() : foreground(), selected);
                name.setGravity(Gravity.CENTER);
                name.setPadding(0, dp(4), 0, 0);
                option.addView(name);
                option.setOnClickListener(v -> {
                    SupergramGlass.setPalette(index);
                    render();
                });
                swatches.addView(option, new LinearLayout.LayoutParams(0, -2, 1));
            }
            group.addView(swatches);
        }
        section("Персонализация");
        row("Темы и обои", "Фон переписки, шрифт и форма сообщений", () -> presentFragment(new ThemeActivity(0)));
        row("Сбросить оформление Supergram", "Прилив, прозрачность 58%", () -> {
            SupergramGlass.resetAppearance();
            render();
        });
    }

    private TextView incoming, outgoing;

    private void addPreview() {
        LinearLayout preview = column();
        preview.setPadding(dp(16), dp(18), dp(16), dp(18));
        GradientDrawable backdrop = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[] {SupergramGlass.swatch(SupergramGlass.palette()), SupergramGlass.secondary(SupergramGlass.palette())});
        backdrop.setCornerRadius(dp(24));
        preview.setBackground(backdrop);
        incoming = label("Встретимся у метро?", 15, foreground(), false);
        outgoing = label("Да, буду в 18:30", 15, foreground(), true);
        for (TextView bubble : new TextView[] {incoming, outgoing}) {
            bubble.setPadding(dp(14), dp(10), dp(14), dp(10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.gravity = bubble == incoming ? Gravity.START : Gravity.END;
            if (bubble == outgoing) lp.topMargin = dp(8);
            preview.addView(bubble, lp);
        }
        updatePreview(SupergramGlass.level());
        list.addView(preview, new LinearLayout.LayoutParams(-1, -2));
    }

    private void updatePreview(int value) {
        int opacity = SupergramGlass.enabled() ? 255 - Math.round(value * 0.561f) : 255;
        incoming.setTextColor(Theme.getColor(Theme.key_chat_messageTextIn));
        outgoing.setTextColor(Theme.getColor(Theme.key_chat_messageTextOut));
        incoming.setBackground(tile(17, alpha(Theme.getColor(Theme.key_chat_inBubble), opacity)));
        outgoing.setBackground(tile(17, alpha(Theme.getColor(Theme.key_chat_outBubble), opacity)));
    }

    private void chats() {
        section("Приватность");
        toggle("Скрывать превью", "Текст, подписи и миниатюры в списке чатов",
                SupergramGlass::masked, SupergramGlass::setMasked);
        note("Для быстрого переключения удерживайте шестерёнку в списке чатов. Уведомления настраиваются отдельно.");
        section("Сообщения");
        row("Мои фразы", "Быстрые ответы для этого аккаунта", () -> SupergramPhrases.show(this, null));
        ruleToggle("Убирать лишние пробелы", "В начале и конце обычного текста", "trim_text");
        ruleToggle("Без предпросмотра ссылок", "Отключить карточки сайтов при отправке", "no_link_preview");
        toggle("Три строки в списке чатов", "Показывать больше текста",
                () -> SharedConfig.useThreeLinesLayout, SharedConfig::setUseThreeLinesLayout);
        section("Перевод на устройстве");
        languageRow(false);
        languageRow(true);
        toggle("Загружать модели только по Wi-Fi", "После первой загрузки можно переводить офлайн",
                () -> SupergramExtras.option("wifi_only", true), value -> SupergramPlugins.option("wifi_only", value));
        note("Нажмите значок перевода в чате для входящих сообщений. Удерживайте его для вставки фразы. Перевод черновика доступен в меню чата.");
    }

    private void languageRow(boolean draft) {
        row(draft ? "Язык черновиков" : "Язык входящих", SupergramLanguages.currentName(draft),
                () -> showDialog(new AlertDialog.Builder(getParentActivity())
                        .setTitle("Переводить на").setItems(SupergramLanguages.NAMES, (dialog, index) -> {
                            SupergramLanguages.select(draft, index);
                            render();
                        }).create()));
    }

    private void media() {
        section("Воспроизведение");
        toggle("Автозапуск GIF", null, SharedConfig::isAutoplayGifs, value -> SharedConfig.toggleAutoplayGifs());
        toggle("Автозапуск видео", null, SharedConfig::isAutoplayVideo, value -> SharedConfig.toggleAutoplayVideo());
        toggle("Повтор стикеров", "Зацикливать анимированные стикеры",
                SharedConfig::loopStickers, value -> SharedConfig.toggleLoopStickers());
        toggle("Потоковое видео", "Начинать просмотр до полной загрузки",
                () -> SharedConfig.streamMedia, value -> SharedConfig.toggleStreamMedia());
        section("Голосовые сообщения");
        toggle("Слушать у уха", "При поднятии телефона", () -> SharedConfig.raiseToListen, value -> SharedConfig.toggleRaiseToListen());
        toggle("Говорить у уха", "Записывать голосовое при поднятии телефона",
                () -> SharedConfig.raiseToSpeak, value -> SharedConfig.toggleRaiseToSpeak());
        section("Интерфейс");
        toggle("Анимации", "Переходы между экранами и элементами",
                SharedConfig::animationsEnabled, value -> SupergramExtras.toggleAnimations());
    }

    private void plugins() {
        section("Python");
        row("Плагины exteraGram", "Установка и настройка .plugin и .elyx",
                () -> presentFragment(new org.telegram.ui.Plugins.PluginsActivity()));
        row("Каталог в Telegram", SupergramPlugins.catalog(),
                () -> Browser.openUrl(getParentActivity(), SupergramPlugins.catalog()));
        row("Изменить каталог", "Выбрать другой публичный канал", this::changeCatalog);
        note("Новые плагины выключены. Совместимость зависит от версии SDK и возможностей плагина.");
        section("Правила текста");
        ruleToggle("Применять правила", "Для новых сообщений без форматирования", "plugins_enabled");
        row("Импортировать правило", "Файл .sgplugin до 64 КБ", this::importRule);
        row("Проверить текст", "Посмотреть результат перед отправкой", () -> {
            EditText input = editor(".hi");
            showDialog(new AlertDialog.Builder(getParentActivity()).setTitle("Проверка правил")
                    .setView(input).setNegativeButton("Отмена", null)
                    .setPositiveButton("Проверить", (d, w) -> info(SupergramPlugins.transform(input.getText().toString())))
                    .create());
        });
        JSONArray plugins = SupergramPlugins.list();
        if (plugins.length() > 0) section("Установленные правила");
        for (int i = 0; i < plugins.length(); i++) {
            JSONObject plugin = plugins.optJSONObject(i);
            if (plugin == null) continue;
            String detail = (plugin.optBoolean("enabled") ? "Включено" : "Выключено")
                    + " · " + plugin.optString("version", "1.0") + "\n" + plugin.optString("description");
            row(plugin.optString("name"), detail, () -> ruleActions(plugin));
        }
        note("Главный переключатель приостанавливает все простые правила, сохраняя выбор каждого из них.");
    }

    private void ruleActions(JSONObject plugin) {
        String id = plugin.optString("id");
        boolean enabled = plugin.optBoolean("enabled");
        String[] actions = {enabled ? "Выключить" : "Включить", "Экспортировать файл", "Удалить"};
        showDialog(new AlertDialog.Builder(getParentActivity()).setTitle(plugin.optString("name"))
                .setItems(actions, (d, n) -> {
                    if (n == 0) {
                        SupergramPlugins.toggle(id, !enabled);
                        render();
                    } else if (n == 1) {
                        exporting = plugin.toString();
                        Intent export = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                        export.addCategory(Intent.CATEGORY_OPENABLE);
                        export.setType("application/json");
                        export.putExtra(Intent.EXTRA_TITLE, id + ".sgplugin");
                        startActivityForResult(export, EXPORT_RULE);
                    } else {
                        showDialog(new AlertDialog.Builder(getParentActivity()).setTitle("Удалить правило?")
                                .setMessage(plugin.optString("name")).setNegativeButton("Отмена", null)
                                .setPositiveButton("Удалить", (a, b) -> {
                                    SupergramPlugins.remove(id);
                                    render();
                                }).create());
                    }
                }).create());
    }

    private void changeCatalog() {
        EditText input = editor(SupergramPlugins.catalog());
        AlertDialog dialog = new AlertDialog.Builder(getParentActivity()).setTitle("Каталог в Telegram")
                .setView(input).setNegativeButton("Отмена", null).setPositiveButton("Сохранить", null).create();
        if (showDialog(dialog) == null) return;
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String value = input.getText().toString().trim();
            if (!value.matches("https://t\\.me/[a-zA-Z0-9_]{5,64}/?")) {
                input.setError("Введите ссылку вида https://t.me/channel_name");
                return;
            }
            SupergramPlugins.catalog(value);
            dialog.dismiss();
            render();
        });
    }

    private void importRule() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        startActivityForResult(intent, IMPORT_RULE);
    }

    private EditText editor(String text) {
        EditText input = new EditText(getContext());
        input.setTextColor(foreground());
        input.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        input.setPadding(dp(20), dp(12), dp(20), dp(12));
        input.setMinHeight(dp(48));
        input.setText(text);
        return input;
    }

    private void info(String text) {
        showDialog(new AlertDialog.Builder(getParentActivity()).setTitle("Supergram")
                .setMessage(text).setPositiveButton("Понятно", null).create());
    }

    @Override public void onResume() {
        super.onResume();
        render();
    }

    @Override public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        super.onActivityResultFragment(requestCode, resultCode, data);
        if (requestCode != IMPORT_RULE && requestCode != EXPORT_RULE) return;
        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
            if (requestCode == EXPORT_RULE) exporting = null;
            return;
        }
        try {
            if (requestCode == EXPORT_RULE) {
                if (exporting == null) return;
                try (OutputStream out = getParentActivity().getContentResolver().openOutputStream(data.getData())) {
                    if (out == null) throw new IOException("Нет доступа к файлу");
                    out.write(exporting.getBytes(StandardCharsets.UTF_8));
                } finally {
                    exporting = null;
                }
                info("Правило сохранено.");
                return;
            }
            String raw;
            try (InputStream in = getParentActivity().getContentResolver().openInputStream(data.getData());
                 ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
                if (in == null) throw new IOException("Нет доступа к файлу");
                byte[] part = new byte[4096];
                int n;
                while ((n = in.read(part)) != -1) {
                    if (buffer.size() + n > 65536) throw new IOException("Максимум 64 КБ");
                    buffer.write(part, 0, n);
                }
                raw = buffer.toString("UTF-8");
            }
            JSONObject plugin = SupergramPlugins.parse(raw);
            String details = plugin.optString("name") + "\n" + plugin.optString("description")
                    + "\n\nКоличество правил — " + plugin.getJSONArray("rules").length()
                    + ". После установки они будут выключены. Плагин с таким же ID будет заменён.";
            showDialog(new AlertDialog.Builder(getParentActivity()).setTitle("Установить правило?")
                    .setMessage(details).setNegativeButton("Отмена", null)
                    .setPositiveButton("Установить", (d, w) -> {
                        try {
                            SupergramPlugins.install(plugin);
                            render();
                        } catch (Exception e) {
                            info(e.getMessage());
                        }
                    }).create());
        } catch (Exception e) {
            info(e.getMessage() == null ? "Не удалось открыть файл" : e.getMessage());
        }
    }
}
