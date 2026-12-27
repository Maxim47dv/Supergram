package org.telegram.ui;

import android.content.Context;
import android.text.Editable;
import android.text.InputFilter;
import android.text.Spanned;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.SupergramTemplate;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.ChatActivityEnterView;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.telegram.messenger.AndroidUtilities.dp;

/** Always user-invoked from a phrase's existing context menu; never sends or saves input. */
final class SupergramTemplateDialog {
    private final BaseFragment parent;
    private final ChatActivityEnterView composer;
    private final Context context;
    private final SupergramTemplate template;
    private final Map<String, String> values = new LinkedHashMap<>();
    private final String date, time;

    private SupergramTemplateDialog(BaseFragment parent, ChatActivityEnterView composer, SupergramTemplate template) {
        this.parent = parent;
        this.composer = composer;
        this.template = template;
        this.context = parent.getContext();
        Date now = new Date();
        date = android.text.format.DateFormat.getDateFormat(context).format(now);
        time = android.text.format.DateFormat.getTimeFormat(context).format(now);
    }

    static void show(BaseFragment parent, ChatActivityEnterView composer, SupergramTemplate template) {
        if (parent.getParentActivity() == null || parent.getContext() == null) return;
        if (!SupergramPhrases.canInsert(composer)) {
            Toast.makeText(parent.getContext(), "В этом чате сейчас нельзя ввести текст", Toast.LENGTH_SHORT).show();
            return;
        }
        if (template.hasTooManyFields()) {
            Toast.makeText(parent.getContext(), "В шаблоне может быть до 6 разных полей", Toast.LENGTH_LONG).show();
            return;
        }
        SupergramTemplateDialog editor = new SupergramTemplateDialog(parent, composer, template);
        if (template.fields().isEmpty()) editor.preview();
        else editor.form();
    }

    private LinearLayout column() {
        LinearLayout stack = new LinearLayout(context);
        stack.setOrientation(LinearLayout.VERTICAL);
        stack.setPadding(dp(20), dp(4), dp(20), dp(8));
        return stack;
    }

    private EditText input(int max) {
        EditText edit = new EditText(context);
        edit.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        edit.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        edit.setGravity(Gravity.TOP | Gravity.START);
        edit.setFilters(new InputFilter[] {new InputFilter.LengthFilter(max)});
        edit.setMaxLines(6);
        return edit;
    }

    private void form() {
        if (parent.getParentActivity() == null) return;
        LinearLayout stack = column();
        Map<String, EditText> inputs = new LinkedHashMap<>();
        for (String name : template.fields()) {
            TextView label = new TextView(context);
            label.setText(name);
            label.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
            stack.addView(label);
            EditText edit = input(SupergramTemplate.MAX_VALUE);
            edit.setId(android.view.View.generateViewId());
            label.setLabelFor(edit.getId());
            edit.setText(values.get(name));
            stack.addView(edit);
            inputs.put(name, edit);
        }
        AlertDialog dialog = new AlertDialog.Builder(context).setTitle("Заполнить шаблон").setView(stack)
                .setNegativeButton("Отмена", null).setPositiveButton("Предпросмотр", null).create();
        if (parent.showDialog(dialog) == null) return;
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            for (Map.Entry<String, EditText> entry : inputs.entrySet()) {
                String value = entry.getValue().getText().toString();
                if (value.trim().isEmpty()) {
                    entry.getValue().setError("Заполните поле");
                    entry.getValue().requestFocus();
                    return;
                }
                values.put(entry.getKey(), value);
            }
            // Don't discard the user's form if expansion exceeds the supported size.
            try { template.fill(values, date, time); }
            catch (IllegalArgumentException ex) {
                Toast.makeText(context, ex.getMessage(), Toast.LENGTH_LONG).show();
                return;
            }
            dialog.dismiss();
            preview();
        });
    }

    private void preview() {
        if (parent.getParentActivity() == null) return;
        SupergramTemplate.Result result = template.fill(values, date, time);
        LinearLayout stack = column();
        EditText preview = input(SupergramTemplate.MAX_OUTPUT);
        preview.setHint("Текст для вставки");
        preview.setMinLines(2);
        preview.setText(result.text);
        Object marker = new Object();
        if (result.cursor >= 0) {
            preview.getText().setSpan(marker, result.cursor, result.cursor, Spanned.SPAN_MARK_MARK);
        }
        preview.setSelection(result.cursor >= 0 ? result.cursor : preview.length());
        stack.addView(preview);
        AlertDialog dialog = new AlertDialog.Builder(context).setTitle("Проверить перед вставкой")
                .setView(stack).setNegativeButton("Отмена", null)
                .setPositiveButton("В черновик", null).create();
        if (parent.showDialog(dialog) == null) return;
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String value = preview.getText().toString();
            if (value.trim().isEmpty()) { preview.setError("Введите текст"); return; }
            if (!SupergramPhrases.canInsert(composer) || !composer.getEditField().isAttachedToWindow()) {
                Toast.makeText(context, "Черновик чата сейчас недоступен", Toast.LENGTH_SHORT).show();
                return;
            }
            EditText field = composer.getEditField();
            Editable draft = field.getText();
            int a = field.getSelectionStart(), b = field.getSelectionEnd();
            int start = a < 0 || b < 0 ? draft.length() : Math.min(a, b);
            int end = a < 0 || b < 0 ? start : Math.max(a, b);
            // Avoid truncation (including the original draft's suffix) by Android filters.
            // Use the live Editable, not a whole-field setText: preserve surrounding spans.
            int projected = draft.length() - (end - start) + value.length();
            // Do not invoke arbitrary filters twice: Android's private undo filter is stateful.
            for (InputFilter filter : field.getFilters()) {
                if (filter instanceof InputFilter.LengthFilter
                        && projected > ((InputFilter.LengthFilter) filter).getMax()) {
                    preview.setError("Текст не помещается в этот черновик");
                    return;
                }
            }
            int caret = preview.getText().getSpanStart(marker);
            dialog.dismiss();
            draft.replace(start, end, value);
            field.setSelection(Math.min(field.length(), start + (caret < 0 ? value.length() : caret)));
            composer.setFieldFocused();
        });
    }
}
