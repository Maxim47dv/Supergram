package org.telegram.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.text.InputFilter;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.SupergramPhraseBook;
import org.telegram.messenger.SupergramExperimentOrder;
import org.telegram.messenger.SupergramSecretExperiments;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.ChatActivityEnterView;

import static org.telegram.messenger.AndroidUtilities.dp;

final class SupergramPhrases {
    private final BaseFragment parent;
    private final ChatActivityEnterView composer;
    private final SharedPreferences preferences;
    private final String key;
    private final SupergramPhraseBook book;

    static void show(BaseFragment parent, ChatActivityEnterView composer) {
        if (parent.getParentActivity() == null) return;
        new SupergramPhrases(parent, composer).open();
    }

    private SupergramPhrases(BaseFragment parent, ChatActivityEnterView composer) {
        this.parent = parent;
        this.composer = composer;
        int account = parent.getCurrentAccount();
        preferences = MessagesController.getMainSettings(account);
        key = "supergram_phrases_" + UserConfig.getInstance(account).getClientUserId();
        book = new SupergramPhraseBook(preferences.getString(key, null));
    }

    private void save() {
        preferences.edit().putString(key, book.serialize()).apply();
        open();
    }

    static boolean canInsert(ChatActivityEnterView input) {
        return input != null && input.getEditField() != null && input.getEditField().isShown()
                && input.getEditField().isEnabled() && input.sendPlainEnabled && !input.isRecordingAudioVideo();
    }

    private void insert(int index) {
        if (!canInsert(composer)) {
            Toast.makeText(parent.getContext(), "В этом чате сейчас нельзя ввести текст", Toast.LENGTH_SHORT).show();
            return;
        }
        EditText field = composer.getEditField();
        int a = field.getSelectionStart();
        int b = field.getSelectionEnd();
        int start = a < 0 || b < 0 ? field.length() : Math.min(a, b);
        int length = a < 0 || b < 0 ? 0 : Math.abs(a - b);
        composer.replaceWithText(start, length, book.entries().get(index), true);
        composer.setFieldFocused();
    }

    private void open() {
        if (parent.getParentActivity() == null) return;
        Context context = parent.getContext();
        LinearLayout items = new LinearLayout(context);
        items.setOrientation(LinearLayout.VERTICAL);
        items.setPadding(dp(16), 0, dp(16), dp(6));
        AlertDialog dialog = new AlertDialog.Builder(context)
                .setTitle("Мои фразы").setView(items)
                .setNegativeButton("Закрыть", null)
                .setPositiveButton("Добавить", (d, w) -> edit(-1)).create();
        if (book.entries().isEmpty()) {
            TextView empty = new TextView(context);
            empty.setText("Добавьте первую фразу для быстрого ответа.");
            empty.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
            empty.setPadding(dp(6), dp(12), dp(6), dp(12));
            items.addView(empty);
        }
        java.util.List<String> phrases = book.entries();
        boolean alphabetic = composer != null && SupergramSecretExperiments.isEnabled(SupergramSecretExperiments.ALPHABETIC_PHRASES);
        java.util.List<Integer> indexes = SupergramExperimentOrder.phraseIndexes(phrases, alphabetic);
        for (int i = 0; i < indexes.size(); i++) {
            int index = indexes.get(i);
            LinearLayout row = new LinearLayout(context);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(dp(52));
            row.setBackground(SupergramGlass.tile(16, SupergramGlass.alpha(SupergramGlass.accent(), 18)));
            TextView label = new TextView(context);
            label.setText(phrases.get(index));
            label.setTextSize(16);
            label.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            label.setMaxLines(3);
            label.setEllipsize(TextUtils.TruncateAt.END);
            label.setPadding(dp(14), dp(12), dp(4), dp(12));
            row.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
            ImageView edit = new ImageView(context);
            edit.setImageResource(R.drawable.group_edit);
            edit.setColorFilter(SupergramGlass.accent());
            edit.setScaleType(ImageView.ScaleType.CENTER);
            edit.setContentDescription("Изменить фразу " + (i + 1));
            edit.setBackground(Theme.getSelectorDrawable(false));
            edit.setOnClickListener(v -> {
                dialog.dismiss();
                options(index);
            });
            row.addView(edit, new LinearLayout.LayoutParams(dp(48), dp(48)));
            row.setFocusable(true);
            row.setOnClickListener(v -> {
                dialog.dismiss();
                if (composer == null) options(index);
                else insert(index);
            });
            row.setOnLongClickListener(v -> {
                dialog.dismiss();
                options(index);
                return true;
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = dp(6);
            items.addView(row, lp);
        }
        parent.showDialog(dialog);
    }

    private void options(int index) {
        String phrase = book.entries().get(index);
        org.telegram.messenger.SupergramTemplate template = new org.telegram.messenger.SupergramTemplate(phrase);
        String moveLabel = composer != null && SupergramSecretExperiments.isEnabled(SupergramSecretExperiments.ALPHABETIC_PHRASES)
                ? "Поднять в исходном списке" : "Поднять наверх";
        String[] actions = composer != null && template.isTemplate()
                ? new String[] {"Изменить", moveLabel, "Удалить", "Заполнить шаблон"}
                : new String[] {"Изменить", moveLabel, "Удалить"};
        parent.showDialog(new AlertDialog.Builder(parent.getContext()).setTitle("Фраза")
                .setItems(actions, (dialog, option) -> {
                    if (option == 3) {
                        SupergramTemplateDialog.show(parent, composer, template);
                        return;
                    }
                    if (option == 0) {
                        edit(index);
                    } else if (option == 1) {
                        book.moveToTop(index);
                        save();
                    } else {
                        parent.showDialog(new AlertDialog.Builder(parent.getContext()).setTitle("Удалить фразу?")
                                .setMessage(book.entries().get(index))
                                .setNegativeButton("Отмена", (d, w) -> open())
                                .setPositiveButton("Удалить", (d, w) -> {
                                    book.remove(index);
                                    save();
                                }).create());
                    }
                }).setNegativeButton("Назад", (d, w) -> open()).create());
    }

    private void edit(int index) {
        EditText input = new EditText(parent.getContext());
        input.setHint("Текст быстрого ответа");
        input.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        input.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        input.setPadding(dp(20), dp(12), dp(20), dp(12));
        input.setMinLines(2);
        input.setMaxLines(6);
        input.setGravity(Gravity.TOP | Gravity.START);
        input.setFilters(new InputFilter[] { new InputFilter.LengthFilter(SupergramPhraseBook.MAX_LENGTH) });
        if (index >= 0) {
            input.setText(book.entries().get(index));
            input.setSelection(input.length());
        }
        AlertDialog editor = new AlertDialog.Builder(parent.getContext())
                .setTitle(index < 0 ? "Новая фраза" : "Изменить фразу")
                .setView(input).setNegativeButton("Отмена", (d, w) -> open())
                .setPositiveButton("Сохранить", null).create();
        if (parent.showDialog(editor) == null) return;
        editor.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                book.put(index, input.getText().toString());
                editor.dismiss();
                save();
            } catch (IllegalArgumentException ex) {
                input.setError(ex.getMessage());
            }
        });
        input.requestFocus();
    }
}
