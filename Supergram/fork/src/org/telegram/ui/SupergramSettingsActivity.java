package org.telegram.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.ImageView;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.inputmethod.EditorInfo;
import org.telegram.messenger.SupergramSettingsSearch;
import org.telegram.messenger.SupergramTapGate;
import org.telegram.messenger.AndroidUtilities;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.SupergramExtras;
import org.telegram.messenger.SupergramMediaGuard;
import org.telegram.messenger.SupergramMediaPolicy;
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
    private HorizontalScrollView bar;
    private EditText search;
    private ImageView clear;
    private int tab, renderingTab;
    private String exporting;
    private String query = "", sectionTitle = "";
    private SupergramSettingsSearch matcher = new SupergramSettingsSearch("");
    private int matches;
    private TextView heading;

    private final SupergramTapGate secretHeaderTaps = new SupergramTapGate(SupergramTapGate.HEADER_GAP_MS);

    @Override public void onPause() {
        secretHeaderTaps.reset();
        super.onPause();
    }

    @Override public View createView(Context context) {
        secretHeaderTaps.reset();
        actionBar.setTitle("Supergram");
        actionBar.setBackButtonDrawable(new SupergramViews.Chevron());
        actionBar.setCastShadows(false);
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override public void onItemClick(int id) {
                if (id == -1) {
                    if (!query.isEmpty()) clearSearch();
                    else finishFragment();
                }
            }
        });
        scroll = new ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);
        if (SupergramIos.enabled()) scroll.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        else scroll.setBackground(new SupergramGlass.Backdrop());
        scroll.setClipToPadding(false);
        scroll.setPadding(dp(16), 0, dp(16), dp(40));
        LinearLayout root = column();
        root.setFocusableInTouchMode(true);
        scroll.addView(root, new ScrollView.LayoutParams(-1, -2));
        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = label("Настройки", 31, foreground(), true);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setLetterSpacing(-0.025f);
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        TextView version = label("0.20", 13, SupergramViews.muted(), true);
        version.setPadding(dp(10), dp(5), dp(10), dp(5));
        version.setBackground(tile(14, alpha(foreground(), 16)));
        header.addView(version);
        header.setPadding(dp(2), dp(9), dp(2), dp(11));
        header.setOnClickListener(v -> {
            if (secretHeaderTaps.tap(android.os.SystemClock.uptimeMillis()) && !isPaused() && isLastFragment())
                presentFragment(new SupergramSecretMenuActivity());
        });
        root.addView(header);
        LinearLayout field = new LinearLayout(context);
        field.setBackground(SupergramIos.enabled()
                ? tile(12, Theme.getColor(Theme.key_dialogSearchBackground)) : tile(15, alpha(foreground(), 19)));
        field.setGravity(Gravity.CENTER_VERTICAL);
        ImageView glass = SupergramViews.icon(context, SupergramIos.enabled() ? R.drawable.sg_ios_search : R.drawable.msg_search, SupergramViews.muted());
        glass.setPadding(dp(11), dp(8), dp(6), dp(8));
        field.addView(glass, new LinearLayout.LayoutParams(dp(39), dp(40)));
        search = new EditText(context);
        search.setSingleLine(true);
        search.setHint("Поиск по настройкам");
        search.setContentDescription("Поиск по настройкам Supergram");
        search.setTextColor(foreground());
        search.setTextSize(16);
        search.setHintTextColor(SupergramViews.muted());
        search.setBackground(null);
        search.setPadding(0, 0, 0, 0);
        search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        search.setOnEditorActionListener((v, action, event) -> {
            AndroidUtilities.hideKeyboard(v);
            return true;
        });
        search.setText(query);
        search.setMinHeight(dp(48));
        field.addView(search, new LinearLayout.LayoutParams(0, -2, 1));
        clear = SupergramViews.icon(context, R.drawable.msg_close, SupergramViews.muted());
        clear.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        clear.setContentDescription("Очистить поиск");
        clear.setPadding(dp(12), dp(12), dp(12), dp(12));
        clear.setOnClickListener(v -> clearSearch());
        field.addView(clear, new LinearLayout.LayoutParams(dp(48), dp(48)));
        root.addView(field);
        bar = new HorizontalScrollView(context);
        bar.setHorizontalScrollBarEnabled(false);
        bar.setFillViewport(true);
        bar.setPadding(0, dp(14), 0, dp(14));
        tabs = new LinearLayout(context);
        bar.addView(tabs, new HorizontalScrollView.LayoutParams(-1, -2));
        root.addView(bar);
        list = column();
        root.addView(list);
        fragmentView = scroll;
        root.requestFocus();
        SupergramPlugins.seed();
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                query = s.toString().trim();
                matcher = new SupergramSettingsSearch(query);
                scroll.scrollTo(0, 0);
                render();
            }
        });
        render();
        return fragmentView;
    }

    private void clearSearch() {
        search.setText("");
        search.clearFocus();
        AndroidUtilities.hideKeyboard(search);
    }

    private LinearLayout column() { return SupergramViews.column(getContext()); }
    private int foreground() { return SupergramViews.ink(); }

    private TextView label(String value, int size, int color, boolean bold) {
        return SupergramViews.label(getContext(), value, size, color, bold);
    }

    private void render() {
        if (list == null || getContext() == null) return;
        actionBar.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        actionBar.setTitleColor(foreground());
        actionBar.setItemsColor(accent(), false);
        fragmentView.invalidate();
        int oldY = scroll.getScrollY();
        clear.setVisibility(search.length() == 0 ? View.GONE : View.VISIBLE);
        bar.setVisibility(query.isEmpty() ? View.VISIBLE : View.GONE);
        SupergramViews.segment(tabs, TABS, tab, index -> {
            tab = index;
            scroll.scrollTo(0, 0);
            AndroidUtilities.hideKeyboard(search);
            render();
        });
        list.removeAllViews();
        matches = 0;
        for (int i = 0; i < TABS.length; i++) {
            if (query.isEmpty() && i != tab) continue;
            renderingTab = i;
            switch (i) {
                case 0: appearance(); break;
                case 1: chats(); break;
                case 2: media(); break;
                case 3: plugins(); break;
            }
        }
        if (!query.isEmpty() && matches == 0) {
            TextView empty = label("Ничего не найдено", 18, foreground(), true);
            empty.setPadding(0, dp(32), 0, dp(5));
            empty.setGravity(Gravity.CENTER);
            list.addView(empty);
            TextView help = label("Попробуйте «Остров», «перевод» или «видео»", 14, SupergramViews.muted(), false);
            help.setGravity(Gravity.CENTER);
            list.addView(help);
        }
        scroll.post(() -> {
            if (scroll != null && !search.hasFocus()) scroll.scrollTo(0, oldY);
        });
    }

    private boolean matches(String title, String detail) {
        if (query.isEmpty()) return true;
        String combined = TABS[renderingTab] + " " + sectionTitle + " " + title + " " + (detail == null ? "" : detail);
        if (sectionTitle.equals("Остров чата")) combined += " закладки сохраненное сохраненные задачи";
        if (title.equals("Стиль iOS")) combined += " айфон iphone";
        return matcher.matches(combined);
    }

    private void section(String title) {
        sectionTitle = title;
        heading = label(query.isEmpty() ? title : TABS[renderingTab] + " · " + title, 13, SupergramViews.muted(), true);
        heading.setPadding(dp(15), dp(19), dp(12), dp(7));
        if (android.os.Build.VERSION.SDK_INT >= 28) heading.setAccessibilityHeading(true);
        heading.setVisibility(View.GONE);
        list.addView(heading);
        group = column();
        group.setPadding(0, dp(2), 0, dp(2));
        group.setBackground(SupergramIos.enabled() ? tile(15, Theme.getColor(Theme.key_windowBackgroundWhite))
                : SupergramGlass.surface(21, SupergramGlass.level() * 55 / 100));
        group.setVisibility(View.GONE);
        list.addView(group, new LinearLayout.LayoutParams(-1, -2));
    }

    private void revealGroup() {
        matches++;
        heading.setVisibility(View.VISIBLE);
        group.setVisibility(View.VISIBLE);
    }

    private void note(String text) {
        if (!query.isEmpty()) return;
        TextView description = label(text, 13, SupergramViews.muted(), false);
        description.setPadding(dp(14), dp(9), dp(14), dp(4));
        list.addView(description);
    }

    private static final int BLUE = 0xFF167CF2, PURPLE = 0xFF7351DC, GREEN = 0xFF129C75,
            ORANGE = 0xFFE55732, TEAL = 0xFF007CBD, PINK = 0xFFCB4073, GREY = 0xFF656A78;

    private LinearLayout item(int symbol, int color, String title, String detail) {
        LinearLayout row = new LinearLayout(getContext());
        if (!matches(title, detail)) return row;
        revealGroup();
        if (group.getChildCount() != 0) {
            View line = new View(getContext());
            line.setBackgroundColor(alpha(foreground(), 27));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 1);
            lp.setMarginStart(dp(57));
            group.addView(line, lp);
        }
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(55));
        row.setPadding(dp(13), dp(7), dp(14), dp(7));
        row.setFocusable(true);
        row.setBackground(SupergramViews.ripple(18));
        ImageView icon = SupergramViews.tileIcon(getContext(), symbol, color);
        LinearLayout.LayoutParams box = new LinearLayout.LayoutParams(dp(31), dp(31));
        box.setMarginEnd(dp(13));
        row.addView(icon, box);
        LinearLayout labels = column();
        labels.setPadding(0, dp(3), dp(7), dp(3));
        labels.addView(label(title, 16, foreground(), false));
        if (detail != null && !detail.isEmpty()) {
            TextView description = label(detail, 13, SupergramViews.muted(), false);
            description.setPadding(0, dp(2), 0, 0);
            labels.addView(description);
        }
        row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
        group.addView(row, new LinearLayout.LayoutParams(-1, -2));
        return row;
    }

    private void row(int symbol, int color, String title, String detail, Runnable click) {
        LinearLayout row = item(symbol, color, title, detail);
        if (row.getParent() == null) return;
        TextView arrow = label("›", 25, alpha(foreground(), 100), false);
        arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(arrow);
        row.setOnClickListener(v -> click.run());
    }

    private void toggle(int symbol, int color, String title, String detail, BooleanSupplier get, Consumer<Boolean> change) {
        LinearLayout row = item(symbol, color, title, detail);
        if (row.getParent() == null) return;
        SupergramViews.Toggle sw = new SupergramViews.Toggle(getContext());
        sw.setContentDescription(title);
        sw.setChecked(get.getAsBoolean());
        sw.setOnClickListener(v -> {
            change.accept(sw.isChecked());
            if (sw.isChecked() != get.getAsBoolean()) sw.setChecked(get.getAsBoolean());
        });
        row.addView(sw, new LinearLayout.LayoutParams(dp(52), dp(48)));
        row.setOnClickListener(v -> sw.performClick());
    }

    private void ruleToggle(int symbol, int color, String title, String detail, String key) {
        toggle(symbol, color, title, detail, () -> SupergramPlugins.option(key), value -> SupergramPlugins.option(key, value));
    }

    private void appearance() {
        if (query.isEmpty()) addPreview();
        section("Оформление");
        toggle(R.drawable.msg_colors, BLUE, "Стиль iOS", "Вкладки, кнопки, цвета, поиск и чаты. После изменения переоткройте приложение", SupergramGlass::ios, value -> {
            SupergramGlass.setIos(value);
            if (query.isEmpty()) updatePreview(SupergramGlass.level());
        });
        toggle(R.drawable.msg_photo_blur, PURPLE, "Прозрачные панели", "Стекло в чатах и списке диалогов", SupergramGlass::enabled, value -> {
            SupergramGlass.setEnabled(value);
            render();
        });
        if (SupergramGlass.enabled() && matches("Прозрачность палитра цвет", "Прилив Ирис Закат Хвоя Лёд")) {
            revealGroup();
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
                    if (!SupergramIos.enabled()) controls.setBackground(SupergramGlass.surface(23, bar.getProgress() * 65 / 100));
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
                option.setPadding(dp(4), dp(6), dp(4), dp(6));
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
                swatches.addView(option, new LinearLayout.LayoutParams(-2, -2, 1));
            }
            HorizontalScrollView colors = new HorizontalScrollView(getContext());
            colors.setHorizontalScrollBarEnabled(false);
            colors.setFillViewport(true);
            colors.addView(swatches, new HorizontalScrollView.LayoutParams(-1, -2));
            group.addView(colors);
        }
        section("Персонализация");
        row(R.drawable.msg_theme, TEAL, "Темы и обои", "Фон переписки, шрифт и форма сообщений", () -> presentFragment(new ThemeActivity(0)));
        row(R.drawable.msg_reset, GREY, "Сбросить оформление", "Стиль iOS, палитра «Лёд», прозрачность 58%", () -> {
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
        if (incoming == null || outgoing == null) return;
        int opacity = SupergramGlass.enabled() ? 255 - Math.round(value * (SupergramGlass.ios() ? 0.39525f : 0.561f)) : 255;
        incoming.setTextColor(Theme.getColor(Theme.key_chat_messageTextIn));
        outgoing.setTextColor(Theme.getColor(Theme.key_chat_messageTextOut));
        incoming.setBackground(previewBubble(Theme.key_chat_inBubble, opacity, false));
        outgoing.setBackground(previewBubble(Theme.key_chat_outBubble, opacity, true));
    }

    private GradientDrawable previewBubble(int key, int opacity, boolean out) {
        int base = SupergramGlass.bubbleColor(key, Theme.getColor(key));
        int radius = SupergramGlass.radius(SharedConfig.bubbleRadius);
        GradientDrawable shape = tile(radius, alpha(base, opacity));
        float r = dp(radius), small = dp(Math.min(6, radius));
        shape.setCornerRadii(new float[] {r,r, r,r, out ? small : r,out ? small : r, out ? r : small,out ? r : small});
        return shape;
    }

    private void chats() {
        section("Остров чата");
        toggle(R.drawable.outline_saved_24, BLUE, "Остров в шапке", "Метки и дела вместо кнопки перевода",
                SupergramGlass::islandButton, SupergramGlass::setIslandButton);
        toggle(R.drawable.msg_list, GREEN, "Счётчик и отметки", "Прогресс дел и полоска у сообщения",
                SupergramGlass::showCount, SupergramGlass::setShowCount);
        toggle(R.drawable.msg_msgbubble, TEAL, "Текст без подписи", "Текст загруженных сообщений в списке меток",
                SupergramGlass::showTitles, SupergramGlass::setShowTitles);
        note("В меню сообщения нажмите «На Остров». У каждого чата и темы свой список. Метки и подписи хранятся на телефоне до выхода из аккаунта. Оригиналы сообщений не копируются.");
        row(R.drawable.msg_help, PURPLE, "Как работает Остров", "Сохранённые сообщения, метки и дела", () -> info(
                "Добавьте метку через меню сообщения. Дайте ей подпись или выберите «Дело». Нажмите на метку для перехода к оригиналу, на кружок слева для завершения дела, на карандаш для изменения. Остров доступен и в меню чата. Если оригинал удалён, открыть его уже нельзя."));
        section("Приватность");
        toggle(R.drawable.outline_header_lock_24, ORANGE, "Скрывать превью", "Текст, подписи и миниатюры в списке чатов",
                SupergramGlass::masked, SupergramGlass::setMasked);
        note("Для быстрого переключения удерживайте шестерёнку в списке чатов. Уведомления настраиваются отдельно.");
        section("Сообщения");
        row(R.drawable.ic_ab_reply, BLUE, "Мои фразы", "Быстрые ответы для этого аккаунта", () -> SupergramPhrases.show(this, null));
        ruleToggle(R.drawable.msg_text_check, GREEN, "Убирать лишние пробелы", "В начале и конце обычного текста", "trim_text");
        ruleToggle(R.drawable.msg_link, TEAL, "Без предпросмотра ссылок", "Отключить карточки сайтов при отправке", "no_link_preview");
        toggle(R.drawable.msg_list, PURPLE, "Три строки в списке чатов", "Показывать больше текста",
                () -> SharedConfig.useThreeLinesLayout, SharedConfig::setUseThreeLinesLayout);
        section("Перевод на устройстве");
        languageRow(false);
        languageRow(true);
        toggle(R.drawable.msg_download, GREEN, "Загружать модели только по Wi-Fi", "После первой загрузки можно переводить офлайн",
                () -> SupergramExtras.option("wifi_only", true), value -> SupergramPlugins.option("wifi_only", value));
        note("Перевод входящих и черновика доступен на Острове и в меню чата. Удерживайте кнопку в шапке для вставки фразы.");
    }

    private void languageRow(boolean draft) {
        row(draft ? R.drawable.msg_edit : R.drawable.msg_translate, draft ? ORANGE : PURPLE, draft ? "Язык черновиков" : "Язык входящих", SupergramLanguages.currentName(draft),
                () -> showDialog(new AlertDialog.Builder(getParentActivity())
                        .setTitle("Переводить на").setItems(SupergramLanguages.NAMES, (dialog, index) -> {
                            SupergramLanguages.select(draft, index);
                            render();
                        }).create()));
    }

    private void media() {
        section("Воспроизведение");
        toggle(R.drawable.msg_gif_add, PINK, "Автозапуск GIF", null, SharedConfig::isAutoplayGifs, value -> SharedConfig.toggleAutoplayGifs());
        toggle(R.drawable.msg_video, BLUE, "Автозапуск видео", null, SharedConfig::isAutoplayVideo, value -> SharedConfig.toggleAutoplayVideo());
        toggle(R.drawable.msg_emoji_stickers, ORANGE, "Повтор стикеров", "Зацикливать анимированные стикеры",
                SharedConfig::loopStickers, value -> SharedConfig.toggleLoopStickers());
        toggle(R.drawable.msg_played, GREEN, "Потоковое видео", "Начинать просмотр до полной загрузки",
                () -> SharedConfig.streamMedia, value -> SharedConfig.toggleStreamMedia());
        section("Голосовые сообщения");
        toggle(R.drawable.msg_voice_speaker, TEAL, "Слушать у уха", "При поднятии телефона", () -> SharedConfig.raiseToListen, value -> SharedConfig.toggleRaiseToListen());
        toggle(R.drawable.msg_voice_unmuted, PINK, "Говорить у уха", "Записывать голосовое при поднятии телефона",
                () -> SharedConfig.raiseToSpeak, value -> SharedConfig.toggleRaiseToSpeak());
        section("Интерфейс");
        toggle(R.drawable.msg_photo_blur, BLUE, "Анимации", "Переходы между экранами и элементами",
                SharedConfig::animationsEnabled, value -> SupergramExtras.toggleAnimations());
        section("Умная автозагрузка");
        mediaGuard(R.drawable.msg_download, BLUE, "Экономить трафик", "Не начинать автозагрузку в сетях, которые Android считает платными или лимитными", SupergramMediaPolicy.METERED);
        mediaGuard(R.drawable.msg_video, GREEN, "Беречь заряд", "Не начинать автозагрузку в режиме энергосбережения Android", SupergramMediaPolicy.POWER_SAVE);
        mediaGuard(R.drawable.msg_folders, TEAL, "Беречь место", "Не начинать автозагрузку, когда Android сообщает о нехватке места", SupergramMediaPolicy.STORAGE_LOW);
        note("Правила действуют на этом устройстве. Уже начатые загрузки не прерываются, а нужный файл можно скачать вручную.");
    }

    private void mediaGuard(int icon, int color, String title, String detail, int flag) {
        toggle(icon, color, title, detail, () -> SupergramMediaGuard.isEnabled(flag),
                value -> SupergramMediaGuard.setEnabled(flag, value));
    }

    private void plugins() {
        section("Python");
        row(R.drawable.msg_settings, PURPLE, "Плагины exteraGram", "Установка и настройка .plugin и .elyx",
                () -> presentFragment(new org.telegram.ui.Plugins.PluginsActivity()));
        row(R.drawable.msg_folders, BLUE, "Каталог в Telegram", SupergramPlugins.catalog(),
                () -> Browser.openUrl(getParentActivity(), SupergramPlugins.catalog()));
        row(R.drawable.msg_edit, ORANGE, "Изменить каталог", "Выбрать другой публичный канал", this::changeCatalog);
        note("Новые плагины выключены. Совместимость зависит от версии SDK и возможностей плагина.");
        section("Правила текста");
        ruleToggle(R.drawable.msg_text_check, GREEN, "Применять правила", "Для новых сообщений без форматирования", "plugins_enabled");
        row(R.drawable.msg_download, TEAL, "Импортировать правило", "Файл .sgplugin до 64 КБ", this::importRule);
        row(R.drawable.msg_search, PURPLE, "Проверить текст", "Посмотреть результат перед отправкой", () -> {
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
            row(R.drawable.msg_text_check, BLUE, plugin.optString("name"), detail, () -> ruleActions(plugin));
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
