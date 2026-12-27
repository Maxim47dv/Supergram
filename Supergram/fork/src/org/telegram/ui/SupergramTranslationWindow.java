package org.telegram.ui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.SupergramExtras;
import org.telegram.messenger.SupergramOfflineTranslator;
import org.telegram.messenger.SupergramTranslationSession;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.ChatActivityEnterView;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.ui.SupergramGlass.accent;
import static org.telegram.ui.SupergramGlass.alpha;
import static org.telegram.ui.SupergramGlass.tile;

/** Translation runs only after a tap, while this dialog is open. */
public final class SupergramTranslationWindow implements NotificationCenter.NotificationCenterDelegate {
    private static final int MAX_ROWS = 60;
    private static final int RECENT = 10;
    private final ChatActivity parent;
    private final int account;
    private final long dialogId;
    private final ChatActivityEnterView composer;
    private final CharSequence draft;
    private final List<MessageObject> history;
    private final MessageObject single;
    private final ArrayDeque<Job> queue = new ArrayDeque<>();
    private final HashSet<Integer> seen = new HashSet<>();
    private final Context context;
    private final LinearLayout rows;
    private final TextView action;
    private final TextView status;
    private boolean closed, listening, busy;
    private int generation;
    private String target;
    private final SupergramTranslationSession session = new SupergramTranslationSession();
    private SupergramTranslationSession.Request<SupergramOfflineTranslator.Callback> activeRequest;

    private static final class Job {
        final String text;
        final TextView output;
        Job(String text, TextView output) {
            this.text = text;
            this.output = output;
        }
    }

    public static void show(ChatActivity parent, int account, long id, List<MessageObject> messages) {
        if (parent.getParentActivity() == null) return;
        ArrayList<MessageObject> recent = new ArrayList<>();
        for (MessageObject message : messages) {
            if (readable(message) && !message.isOutOwner() && message.getDialogId() == id) {
                recent.add(message);
                if (recent.size() == RECENT) break;
            }
        }
        new SupergramTranslationWindow(parent, account, id, recent, null, null);
    }

    public static void showMessage(ChatActivity parent, MessageObject message) {
        if (parent.getParentActivity() != null && readable(message)) {
            new SupergramTranslationWindow(parent, parent.getCurrentAccount(), message.getDialogId(), null, message, null);
        }
    }

    public static void showDraft(ChatActivity parent, ChatActivityEnterView composer) {
        if (parent.getParentActivity() == null) return;
        if (!SupergramPhrases.canInsert(composer) || composer.getFieldText() == null
                || composer.getFieldText().toString().trim().isEmpty()) {
            Toast.makeText(parent.getContext(), "Сначала напишите текст в чате", Toast.LENGTH_SHORT).show();
            return;
        }
        new SupergramTranslationWindow(parent, parent.getCurrentAccount(), 0, null, null, composer);
    }

    private static boolean readable(MessageObject message) {
        return message != null && message.messageOwner != null && message.messageOwner.message != null
                && !message.messageOwner.message.trim().isEmpty();
    }

    private SupergramTranslationWindow(ChatActivity parent, int account, long dialogId,
            List<MessageObject> history, MessageObject single, ChatActivityEnterView composer) {
        this.parent = parent;
        this.account = account;
        this.dialogId = dialogId;
        this.history = history;
        this.single = single;
        this.composer = composer;
        this.draft = composer == null ? null : new SpannableString(composer.getFieldText());
        this.context = parent.getParentActivity();
        target = SupergramLanguages.code(draft != null);
        LinearLayout body = column();
        body.setPadding(dp(18), 0, dp(18), dp(10));
        LinearLayout controls = new LinearLayout(context);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        controls.addView(languages(), new LinearLayout.LayoutParams(0, -2, 1));
        action = label(history == null ? "Перевести" : "Начать", 15, accent());
        action.setGravity(Gravity.CENTER);
        action.setTypeface(Typeface.DEFAULT_BOLD);
        action.setMinHeight(dp(48));
        action.setPadding(dp(14), dp(8), dp(14), dp(8));
        action.setBackground(tile(23, alpha(accent(), 28)));
        action.setOnClickListener(v -> {
            if (listening) pause();
            else begin();
        });
        controls.addView(action);
        body.addView(controls);
        status = label("", 13, alpha(foreground(), 182));
        status.setPadding(dp(4), dp(12), dp(4), dp(10));
        body.addView(status);
        rows = column();
        body.addView(rows);
        reset();
        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle(draft == null ? "Переводчик" : "Перевод черновика")
                .setView(body).setNegativeButton("Закрыть", null)
                .setOnPreDismissListener(ignored -> close()).create();
        parent.showDialog(dialog, ignored -> close());
    }

    private Spinner languages() {
        Spinner spinner = new Spinner(context, Spinner.MODE_DROPDOWN);
        spinner.setContentDescription("Язык перевода");
        spinner.setMinimumHeight(dp(48));
        spinner.setDropDownWidth(dp(200));
        spinner.setPopupBackgroundDrawable(tile(16, Theme.getColor(Theme.key_windowBackgroundWhite)));
        spinner.setAdapter(new ArrayAdapter<String>(context, android.R.layout.simple_spinner_item, SupergramLanguages.NAMES) {
            @Override public View getView(int index, View recycled, ViewGroup container) {
                TextView name = label(getItem(index), 15, foreground());
                name.setSingleLine();
                name.setEllipsize(TextUtils.TruncateAt.END);
                name.setPadding(dp(4), dp(10), 0, dp(10));
                return name;
            }
            @Override public View getDropDownView(int index, View recycled, ViewGroup container) {
                TextView name = label(getItem(index), 16, foreground());
                name.setPadding(dp(16), dp(12), dp(16), dp(12));
                name.setMinHeight(dp(48));
                return name;
            }
        });
        spinner.setSelection(SupergramLanguages.index(draft != null));
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onNothingSelected(AdapterView<?> view) {}
            @Override public void onItemSelected(AdapterView<?> view, View selected, int index, long id) {
                if (closed || index == SupergramLanguages.index(draft != null)) return;
                SupergramLanguages.select(draft != null, index);
                target = SupergramLanguages.code(draft != null);
                reset();
            }
        });
        return spinner;
    }

    private void reset() {
        stop();
        rows.removeAllViews();
        seen.clear();
        action.setEnabled(true);
        action.setText(history == null ? "Перевести" : "Начать");
        String explanation = history != null ? "Последние и новые входящие сообщения, пока окно открыто."
                : draft != null ? "Сначала проверьте перевод. Заменить текст можно отдельной кнопкой."
                : "Перевод выполняется на устройстве.";
        status.setText(explanation + (SupergramExtras.option("wifi_only", true)
                ? " Первая загрузка модели по Wi-Fi." : " Для первой загрузки модели нужен интернет."));
        if (draft != null) rows.addView(label(draft.toString(), 16, foreground()));
        if (single != null) rows.addView(label(single.messageOwner.message, 16, foreground()));
    }

    private void begin() {
        if (closed || busy) return;
        if (history == null) {
            rows.removeAllViews();
            action.setEnabled(false);
            status.setText("Подготовка перевода…");
            add(draft == null ? single.messageOwner.message : draft.toString(),
                    draft != null || (!parent.isPeerNoForwards() && !single.messageOwner.noforwards));
        } else {
            listening = true;
            action.setText("Пауза");
            status.setText("Автоперевод включён. Новые сообщения появятся сверху.");
            NotificationCenter.getInstance(account).addObserver(this, NotificationCenter.didReceiveNewMessages);
            for (int i = history.size() - 1; i >= 0; i--) receive(history.get(i));
            if (seen.isEmpty()) status.setText("Ожидание новых входящих сообщений…");
        }
    }

    private void receive(MessageObject message) {
        if (!listening || !readable(message) || message.isOutOwner() || message.getDialogId() != dialogId) return;
        if (parent.getThreadId() != 0 && message.getTopicId() != parent.getThreadId()) return;
        if (seen.contains(message.getId())) return;
        if (seen.size() >= MAX_ROWS) {
            unsubscribe();
            action.setText("Заново");
            action.setOnClickListener(v -> {
                action.setOnClickListener(button -> {
                    if (listening) pause();
                    else begin();
                });
                reset();
                begin();
            });
            status.setText("Показано 60 сообщений. Начните заново, чтобы продолжить.");
            return;
        }
        seen.add(message.getId());
        add(message.messageOwner.message, !parent.isPeerNoForwards() && !message.messageOwner.noforwards);
    }

    private void add(String source, boolean selectable) {
        LinearLayout card = column();
        card.setBackground(tile(18, alpha(accent(), 19)));
        card.setPadding(dp(14), dp(12), dp(14), dp(12));
        TextView original = label(source, 14, alpha(foreground(), 187));
        original.setTextIsSelectable(selectable);
        card.addView(original);
        TextView output = label("Переводим…", 16, foreground());
        output.setTextIsSelectable(selectable);
        output.setPadding(0, dp(8), 0, 0);
        card.addView(output);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(8);
        rows.addView(card, 0, params);
        queue.addLast(new Job(source, output));
        next();
    }

    private void next() {
        if (closed || busy || queue.isEmpty()) return;
        busy = true;
        Job job = queue.removeFirst();
        int request = generation;
        SupergramOfflineTranslator.Callback callback = new SupergramOfflineTranslator.Callback() {
            @Override public void success(String result) { complete(result, true); }
            @Override public void failure(String error) { complete(error, false); }
            private void complete(String result, boolean success) {
                AndroidUtilities.runOnUIThread(() -> {
                    if (closed || request != generation) return;
                    activeRequest = null;
                    if (success) session.remember(job.text, result);
                    job.output.setText(result);
                    busy = false;
                    if (history == null) {
                        action.setEnabled(true);
                        action.setText("Повторить");
                        status.setText(success ? "Перевод на устройстве" : "Не удалось перевести");
                        if (success && draft != null) offerReplacement(result);
                    } else if (listening) {
                        status.setText("Автоперевод включён · " + seen.size() + " из " + MAX_ROWS);
                    }
                    next();
                });
            }
        };
        String cached = session.find(job.text);
        if (cached != null) {
            callback.success(cached);
            return;
        }
        activeRequest = new SupergramTranslationSession.Request<>(callback);
        SupergramOfflineTranslator.translate(job.text, target, SupergramExtras.option("wifi_only", true), activeRequest);
    }

    private void offerReplacement(String result) {
        TextView replace = label("Заменить черновик", 16, accent());
        replace.setGravity(Gravity.CENTER);
        replace.setMinHeight(dp(48));
        replace.setBackground(tile(18, alpha(accent(), 26)));
        replace.setOnClickListener(v -> {
            boolean restore = replace.isSelected();
            CharSequence expected = restore ? result : draft;
            if (!SupergramPhrases.canInsert(composer) || !TextUtils.equals(expected, composer.getFieldText())) {
                status.setText("Черновик изменился. Откройте перевод заново.");
                replace.setEnabled(false);
                return;
            }
            composer.setFieldText(restore ? draft : result);
            replace.setSelected(!restore);
            replace.setText(restore ? "Заменить черновик" : "Вернуть оригинал");
            status.setText(restore ? "Оригинал восстановлен" : "Перевод вставлен в поле ввода");
        });
        rows.addView(replace);
    }

    private void unsubscribe() {
        if (!listening) return;
        listening = false;
        NotificationCenter.getInstance(account).removeObserver(this, NotificationCenter.didReceiveNewMessages);
    }

    private void pause() {
        unsubscribe();
        status.setText("Приём новых сообщений приостановлен");
        action.setText("Продолжить");
    }

    private void stop() {
        unsubscribe();
        if (activeRequest != null) {
            activeRequest.cancel();
            activeRequest = null;
        }
        session.clear();
        generation++;
        busy = false;
        queue.clear();
    }

    private void close() {
        if (closed) return;
        closed = true;
        stop();
    }

    private int foreground() { return Theme.getColor(Theme.key_windowBackgroundWhiteBlackText); }

    private LinearLayout column() {
        LinearLayout view = new LinearLayout(context);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }

    private TextView label(String value, int size, int color) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        return view;
    }

    @Override public void didReceivedNotification(int id, int currentAccount, Object... args) {
        if (closed || !listening || currentAccount != account || id != NotificationCenter.didReceiveNewMessages
                || args.length < 2 || !(args[0] instanceof Long) || ((Long) args[0]) != dialogId
                || !(args[1] instanceof List<?>) || (args.length > 2 && Boolean.TRUE.equals(args[2]))) return;
        for (Object item : (List<?>) args[1]) {
            if (item instanceof MessageObject) receive((MessageObject) item);
        }
    }
}
