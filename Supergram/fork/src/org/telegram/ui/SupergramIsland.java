package org.telegram.ui;

import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.Toast;

import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.SupergramIslandBook;
import org.telegram.messenger.SupergramIslandBook.Entry;
import org.telegram.messenger.UserObject;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;

import java.util.Collection;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.SupergramIslandBook.*;
import static org.telegram.ui.SupergramGlass.alpha;

/** Lives as long as a chat header. No static references to messages, accounts or activities. */
final class SupergramIsland {
    final ChatActivity chat;
    final Runnable translate, phrases, draft;
    private final Runnable invalidateRows;
    private final ActionBarMenuItem button;
    private final Badge badge = new Badge();
    private SupergramIslandBook book = new SupergramIslandBook(null);
    private String scope;
    private String snapshot;
    private SupergramIslandSheet sheet;

    SupergramIsland(ChatActivity chat, ActionBarMenu menu, Runnable translate, Runnable phrases,
                    Runnable draft, Runnable invalidateRows) {
        this.chat = chat;
        this.translate = translate;
        this.phrases = phrases;
        this.draft = draft;
        this.invalidateRows = invalidateRows;
        button = menu.addItem(190912, R.drawable.msg_translate);
        button.setOnLongClickListener(view -> {
            phrases.run();
            return true;
        });
        refresh();
    }

    private boolean supported() {
        return chat.getChatMode() == ChatActivity.MODE_DEFAULT && chat.getDialogId() != 0
                && chat.getDialogId() != UserObject.VERIFY && !UserObject.isReplyUser(chat.getDialogId())
                && !chat.isSecretChat() && chat.getUserConfig().getClientUserId() > 0;
    }

    private String currentScope() {
        if (!supported()) return null;
        return key(chat.getUserConfig().getClientUserId(), chat.getDialogId(), chat.getThreadId());
    }

    private SharedPreferences prefs() { return chat.getUserConfig().getPreferences(); }

    void refresh() {
        String next = currentScope();
        String data = next == null ? null : prefs().getString(next, null);
        if (!java.util.Objects.equals(next, scope) || !java.util.Objects.equals(data, snapshot)) {
            boolean switched = !java.util.Objects.equals(next, scope);
            scope = next;
            snapshot = data;
            book = new SupergramIslandBook(data);
            if (sheet != null) {
                if (switched) sheet.dismiss();
                else sheet.render();
            }
            invalidateRows.run();
        }
        updateBadge();
    }

    private void updateBadge() {
        boolean visible = scope != null && SupergramGlass.islandButton();
        if (visible) {
            badge.update(book.all().size(), book.count(TODO), book.count(DONE));
            button.setIcon(badge);
        } else {
            button.setIcon(R.drawable.msg_translate);
        }
        String count = visible && SupergramGlass.showCount() ? ". Сохранено " + book.all().size()
                + ", дел осталось " + book.count(TODO) : "";
        button.setContentDescription((visible ? "Остров чата" : "Переводчик Supergram") + count
                + ". Удерживайте для быстрых ответов");
    }

    void tap() {
        if (supported() && SupergramGlass.islandButton()) show();
        else translate.run();
    }

    void show() {
        refresh();
        if (scope == null || chat.getParentActivity() == null) return;
        SupergramIslandSheet panel = new SupergramIslandSheet(this, scope);
        sheet = panel;
        panel.show();
    }

    void closed(SupergramIslandSheet panel) {
        if (sheet == panel) sheet = null;
    }

    boolean isCurrent(String expected) {
        return expected != null && expected.equals(scope) && expected.equals(currentScope())
                && chat.getParentActivity() != null;
    }

    SupergramIslandBook book() { return book; }

    boolean canMark(MessageObject m) {
        return supported() && m != null && m.messageOwner != null && m.getDialogId() == chat.getDialogId()
                && m.getId() > 0 && m.messageOwner.date > 0 && !m.deleted && !m.isSending()
                && m.messageOwner.action == null && !m.isSponsored() && !m.isEphemeral()
                && !chat.isPeerNoForwards() && !m.messageOwner.noforwards && m.canForwardMessage()
                && m.type != MessageObject.TYPE_PAID_MEDIA && m.type != MessageObject.TYPE_STORY
                && m.type != MessageObject.TYPE_STORY_MENTION && !m.hasRevealedExtendedMedia()
                && !m.isSecretMedia() && !m.isVoiceOnce() && !m.isRoundOnce()
                && !m.needDrawBluredPreview() && !m.isHiddenSensitive() && !m.isExpiredStory()
                && m.messageOwner.ttl_period == 0 && m.messageOwner.ttl == 0 && m.messageOwner.destroyTime == 0;
    }

    void choose(MessageObject message) {
        refresh();
        if (!canMark(message) || scope == null || chat.getParentActivity() == null) return;
        int id = message.getId();
        Entry previous = book.find(id);
        if (previous != null) {
            SupergramIslandSheet.edit(this, scope, id, previous.date, previous, null);
        } else {
            SupergramIslandSheet.edit(this, scope, id, message.messageOwner.date, null, message);
        }
    }

    String liveTitle(int id) {
        if (SupergramGlass.showTitles() && !SupergramGlass.masked()) {
            MessageObject message = chat.supergramLoadedMessage(id);
            if (canMark(message) && !message.hasMediaSpoilers()
                    && (message.messageOwner.entities == null || message.messageOwner.entities.isEmpty())) {
                String text = message.messageOwner.message;
                if (text != null && !text.trim().isEmpty()) return text.trim().replace('\n', ' ');
            }
        }
        return "Сообщение №" + id;
    }

    private void persist() {
        snapshot = book.all().isEmpty() ? null : book.serialize();
        if (snapshot == null) prefs().edit().remove(scope).apply();
        else prefs().edit().putString(scope, snapshot).apply();
        updateBadge();
        invalidateRows.run();
        if (sheet != null) sheet.render();
    }

    boolean put(String expected, int id, int date, int state, String note, boolean adding) {
        if (!isCurrent(expected)) return false;
        refresh();
        if (!adding && book.find(id) == null) return false;
        try {
            book.put(id, date, state, note);
            persist();
            return true;
        } catch (IllegalArgumentException e) {
            toast(e.getMessage());
            return false;
        }
    }

    void remove(String expected, int id) {
        if (!isCurrent(expected)) return;
        refresh();
        if (book.remove(id)) persist();
    }

    void deleted(Collection<Integer> ids) {
        if (scope == null || !scope.equals(currentScope())) return;
        refresh();
        if (book.removeDeleted(ids)) persist();
    }

    void toast(String text) {
        if (chat.getContext() != null) Toast.makeText(chat.getContext(), text, Toast.LENGTH_SHORT).show();
    }

    /** Draw a thin coloured tab on the free edge of a saved text bubble, outside its text. */
    void marker(Canvas canvas, Rect bounds, MessageObject message, float opacity) {
        if (scope == null || !SupergramGlass.showCount() || message == null
                || message.getDialogId() != chat.getDialogId() || message.type != MessageObject.TYPE_TEXT) return;
        Entry entry = book.find(message.getId());
        if (entry == null || bounds.height() < dp(24)) return;
        float center = bounds.exactCenterY();
        float x = message.isOutOwner() ? bounds.left + dp(3) : bounds.right - dp(3);
        int color = entry.state == TODO ? 0xFFFF9500 : entry.state == DONE ? 0xFF30C66C : SupergramGlass.accent();
        badge.paint.setStyle(Paint.Style.FILL);
        badge.paint.setColor(alpha(color, Math.round(235 * Math.max(0, Math.min(1, opacity)))));
        canvas.drawRoundRect(x - dp(1.5f), center - dp(7), x + dp(1.5f), center + dp(7), dp(2), dp(2), badge.paint);
    }

    /** Uses one existing toolbar slot. The white bookmark and the task arc are drawn at any density. */
    private static final class Badge extends Drawable {
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path ribbon = new Path();
        private int opacity = 255;
        private String number = "";
        private float fraction;
        private boolean tasks;

        Badge() {
            paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            paint.setTextAlign(Paint.Align.CENTER);
            ribbon.moveTo(-4, -5);
            ribbon.quadTo(-4, -6.5f, -2.5f, -6.5f);
            ribbon.lineTo(2.5f, -6.5f);
            ribbon.quadTo(4, -6.5f, 4, -5);
            ribbon.lineTo(4, 6);
            ribbon.lineTo(0, 3.2f);
            ribbon.lineTo(-4, 6);
            ribbon.close();
        }

        void update(int count, int open, int done) {
            number = count > 0 && SupergramGlass.showCount() ? String.valueOf(count) : "";
            tasks = open + done > 0 && SupergramGlass.showCount();
            fraction = tasks ? done / (float) (open + done) : 0;
            invalidateSelf();
        }

        @Override public int getIntrinsicWidth() { return dp(44); }
        @Override public int getIntrinsicHeight() { return dp(32); }

        @Override public void draw(Canvas canvas) {
            Rect r = getBounds();
            canvas.save();
            canvas.translate(r.exactCenterX(), r.exactCenterY());
            float scale = Math.min(r.width() / 44f, r.height() / 32f);
            canvas.scale(scale, scale);
            float width = number.isEmpty() ? 16 : 21;
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(alpha(0xFF10131E, opacity));
            canvas.drawRoundRect(-width, -13.5f, width, 13.5f, 13.5f, 13.5f, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1);
            paint.setColor(alpha(0xFFFFFFFF, opacity / 4));
            canvas.drawRoundRect(-width, -13.5f, width, 13.5f, 13.5f, 13.5f, paint);
            if (tasks) {
                paint.setStrokeWidth(2);
                paint.setStrokeCap(Paint.Cap.ROUND);
                paint.setColor(alpha(0xFFFFAC3C, opacity));
                canvas.drawArc(-18, -10, 2, 10, -90, 360, false, paint);
                paint.setColor(alpha(0xFF4BDC91, opacity));
                canvas.drawArc(-18, -10, 2, 10, -90, 360 * fraction, false, paint);
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(alpha(number.isEmpty() ? 0xFF99CFFF : 0xFFFFFFFF, opacity));
            if (!number.isEmpty()) {
                paint.setTextSize(number.length() > 1 ? 11 : 13);
                canvas.drawText(number, 10, 4.5f, paint);
                canvas.translate(-8, 0);
            }
            canvas.drawPath(ribbon, paint);
            canvas.restore();
        }

        @Override public void setAlpha(int a) { opacity = a; invalidateSelf(); }
        @Override public void setColorFilter(ColorFilter filter) { /* The pill supplies its own contrast. */ }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
