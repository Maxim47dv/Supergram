package org.telegram.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.SupergramExperimentOrder;
import org.telegram.messenger.SupergramSecretExperiments;
import org.telegram.messenger.SupergramIslandBook;
import org.telegram.messenger.SupergramIslandBook.Entry;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.SupergramIslandBook.*;
import static org.telegram.ui.SupergramGlass.*;
import static org.telegram.ui.SupergramViews.*;

final class SupergramIslandSheet {
    private final SupergramIsland owner;
    private final String scope;
    private final Context context;
    private final BottomSheet dialog;
    private final LinearLayout list, segments;
    private final TextView subtitle;
    private final ScrollView scroll;
    private final SimpleDateFormat date = new SimpleDateFormat("d MMM yyyy · HH:mm", new Locale("ru"));
    private int filter;

    SupergramIslandSheet(SupergramIsland owner, String scope) {
        this.owner = owner;
        this.scope = scope;
        context = owner.chat.getParentActivity();
        scroll = new ScrollView(context) {
            @Override protected void onMeasure(int width, int height) {
                int limit = Math.round(getResources().getDisplayMetrics().heightPixels * 0.73f);
                if (MeasureSpec.getMode(height) != MeasureSpec.UNSPECIFIED) limit = Math.min(limit, MeasureSpec.getSize(height));
                super.onMeasure(width, MeasureSpec.makeMeasureSpec(limit, MeasureSpec.AT_MOST));
            }
        };
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout root = column(context);
        root.setPadding(dp(16), dp(3), dp(16), dp(18));
        scroll.addView(root, new ScrollView.LayoutParams(-1, -2));
        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = label(context, "Остров чата", 25, ink(), true);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        TextView close = label(context, "Готово", 16, accent(), true);
        close.setMinHeight(dp(48));
        close.setPadding(dp(8), 0, dp(4), 0);
        close.setOnClickListener(v -> dismiss());
        header.addView(close);
        root.addView(header);
        subtitle = label(context, "", 13, muted(), false);
        subtitle.setPadding(0, 0, 0, dp(13));
        root.addView(subtitle);

        LinearLayout shortcuts = new LinearLayout(context);
        shortcut(shortcuts, R.drawable.msg_translate, "Перевод", owner.translate);
        shortcut(shortcuts, R.drawable.ic_ab_reply, "Фразы", owner.phrases);
        shortcut(shortcuts, R.drawable.msg_edit, "Черновик", owner.draft);
        root.addView(shortcuts);
        segments = new LinearLayout(context);
        LinearLayout.LayoutParams controls = new LinearLayout.LayoutParams(-1, -2);
        controls.setMargins(0, dp(16), 0, dp(12));
        root.addView(segments, controls);
        list = column(context);
        root.addView(list);
        TextView hint = label(context, "Только на этом устройстве. Нажмите на запись, чтобы перейти к сообщению. Карандаш меняет подпись и тип метки.", 13, muted(), false);
        hint.setPadding(dp(5), dp(12), dp(5), dp(4));
        root.addView(hint);
        dialog = new BottomSheet.Builder(context).setCustomView(scroll).create();
        dialog.setCanDismissWithSwipe(false);
    }

    private void shortcut(LinearLayout line, int iconId, String name, Runnable action) {
        LinearLayout button = column(context);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(2), dp(11), dp(2), dp(10));
        button.setBackground(tile(17, alpha(accent(), Theme.isCurrentThemeDark() ? 39 : 23)));
        button.setForeground(ripple(17));
        button.addView(icon(context, iconId, accent()), new LinearLayout.LayoutParams(dp(23), dp(23)));
        TextView caption = label(context, name, 13, accent(), true);
        caption.setGravity(Gravity.CENTER);
        caption.setPadding(0, dp(4), 0, 0);
        button.addView(caption);
        button.setOnClickListener(v -> {
            dismiss();
            if (owner.isCurrent(scope)) action.run();
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        if (line.getChildCount() != 0) lp.setMarginStart(dp(7));
        line.addView(button, lp);
    }

    void show() {
        render();
        if (owner.chat.showDialog(dialog, d -> owner.closed(this)) == null) owner.closed(this);
    }

    void dismiss() { dialog.dismiss(); }

    void render() {
        SupergramIslandBook book = owner.book();
        int open = book.count(TODO), done = book.count(DONE);
        subtitle.setText(open + done == 0 ? "Личные метки  ·  " + book.all().size() + " из " + CAPACITY
                : "Выполнено дел  ·  " + done + " из " + (open + done));
        segment(segments, new String[] {"Все " + book.all().size(), "Дела " + open, "Готовые " + done},
                filter, value -> {
                    filter = value;
                    render();
                    scroll.scrollTo(0, 0);
                });
        list.removeAllViews();
        boolean todoFirst = filter == 0 && SupergramSecretExperiments.isEnabled(SupergramSecretExperiments.TODO_FIRST);
        for (Entry entry : SupergramExperimentOrder.islandRows(book.all(), todoFirst)) {
            if (filter != 0 && entry.state != filter) continue;
            addRow(entry);
        }
        if (list.getChildCount() == 0) {
            LinearLayout empty = column(context);
            empty.setBackground(tile(20, alpha(accent(), 17)));
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(18), dp(24), dp(18), dp(24));
            empty.addView(icon(context, R.drawable.outline_saved_24, accent()), new LinearLayout.LayoutParams(dp(32), dp(32)));
            String title = filter == TODO ? "Нет открытых дел" : filter == DONE ? "Пока нет выполненных дел" : "Сохраните первое сообщение";
            TextView heading = label(context, title, 17, ink(), true);
            heading.setGravity(Gravity.CENTER);
            heading.setPadding(0, dp(9), 0, dp(5));
            empty.addView(heading);
            TextView guide = label(context, filter == DONE
                    ? "Нажмите на кружок слева от дела, когда закончите."
                    : "Откройте меню сообщения и выберите «На Остров». Добавьте подпись или превратите сообщение в дело.", 14, muted(), false);
            guide.setGravity(Gravity.CENTER);
            empty.addView(guide);
            list.addView(empty);
        }
    }

    private void addRow(Entry entry) {
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(68));
        row.setBackground(tile(17, alpha(ink(), 13)));
        row.setForeground(ripple(17));
        if (entry.state == BOOKMARK) {
            ImageView ribbon = icon(context, R.drawable.outline_saved_24, accent());
            ribbon.setPadding(dp(12), dp(12), dp(12), dp(12));
            row.addView(ribbon, new LinearLayout.LayoutParams(dp(48), dp(48)));
        } else {
            boolean checked = entry.state == DONE;
            TextView check = label(context, checked ? "✓" : "○", checked ? 23 : 29,
                    checked ? 0xFF219D58 : accent(), true);
            check.setGravity(Gravity.CENTER);
            check.setContentDescription(checked ? "Вернуть в дела" : "Отметить выполненным");
            check.setOnClickListener(v -> owner.put(scope, entry.id, entry.date, checked ? TODO : DONE, entry.note, false));
            row.addView(check, new LinearLayout.LayoutParams(dp(48), dp(48)));
        }
        LinearLayout body = column(context);
        body.setPadding(0, dp(11), 0, dp(11));
        String title = entry.note.isEmpty() ? owner.liveTitle(entry.id) : entry.note;
        TextView text = label(context, title, 16, entry.state == DONE ? muted() : ink(), true);
        text.setMaxLines(2);
        text.setEllipsize(TextUtils.TruncateAt.END);
        if (entry.state == DONE) text.setPaintFlags(text.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
        body.addView(text);
        TextView when = label(context, date.format(new Date(entry.date * 1000L)), 13, muted(), false);
        when.setPadding(0, dp(3), 0, 0);
        body.addView(when);
        row.addView(body, new LinearLayout.LayoutParams(0, -2, 1));
        row.setOnClickListener(v -> {
            if (!owner.isCurrent(scope)) return;
            dismiss();
            owner.chat.scrollToMessageId(entry.id, 0, true, 0, true, 0);
        });
        ImageView pen = icon(context, R.drawable.msg_edit, accent());
        pen.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        pen.setContentDescription("Изменить метку");
        pen.setPadding(dp(14), dp(14), dp(14), dp(14));
        pen.setOnClickListener(v -> {
            dismiss();
            edit(owner, scope, entry.id, entry.date, entry, null);
        });
        row.addView(pen, new LinearLayout.LayoutParams(dp(48), dp(48)));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        if (list.getChildCount() > 0) params.topMargin = dp(6);
        list.addView(row, params);
    }

    static void edit(SupergramIsland owner, String scope, int id, int date, Entry existing, MessageObject added) {
        if (!owner.isCurrent(scope)) return;
        Context context = owner.chat.getParentActivity();
        LinearLayout form = column(context);
        form.setPadding(dp(18), 0, dp(18), dp(4));
        int[] state = {existing == null ? BOOKMARK : existing.state};
        String[] names = {"Метка", "Дело", "Готово"};
        LinearLayout bar = new LinearLayout(context);
        segment(bar, names, state[0], new java.util.function.IntConsumer() {
            @Override public void accept(int value) {
                state[0] = value;
                segment(bar, names, value, this);
            }
        });
        form.addView(bar);
        EditText input = new EditText(context);
        input.setTextColor(ink());
        input.setTextSize(16);
        input.setHintTextColor(muted());
        input.setHint("Подпись для себя");
        input.setContentDescription("Личная подпись, до 160 символов");
        input.setMaxLines(3);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setFilters(new InputFilter[] {new InputFilter.LengthFilter(MAX_NOTE)});
        input.setPadding(dp(12), dp(14), dp(12), dp(14));
        input.setBackground(tile(14, alpha(ink(), 18)));
        if (existing != null) {
            input.setText(existing.note);
            input.setSelection(input.length());
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(13), 0, dp(9));
        form.addView(input, lp);
        form.addView(label(context, "Подпись видна только вам. Без неё будет виден номер или текст загруженного сообщения.", 13, muted(), false));
        AlertDialog.Builder builder = new AlertDialog.Builder(context)
                .setTitle(existing == null ? "На Остров" : "Изменить метку")
                .setView(form).setNegativeButton("Отмена", null)
                .setPositiveButton("Сохранить", (d, w) -> {
                    if (added != null && !owner.canMark(added)) {
                        owner.toast("Сообщение уже недоступно");
                        return;
                    }
                    if (owner.put(scope, id, date, state[0], input.getText().toString(), existing == null)) {
                        owner.toast(existing == null ? "Сохранено на Острове" : "Метка обновлена");
                    }
                });
        if (existing != null) {
            builder.setNeutralButton("Убрать", (d, w) -> owner.chat.showDialog(new AlertDialog.Builder(context)
                    .setTitle("Убрать с Острова?")
                    .setMessage("Удалится метка вместе с подписью. Сообщение останется в чате.")
                    .setNegativeButton("Отмена", null)
                    .setPositiveButton("Убрать", (a, b) -> owner.remove(scope, id)).create()));
        }
        owner.chat.showDialog(builder.create());
    }
}
