"""Install the Supergram rendering hooks on the pinned Telegram Android source."""
from pathlib import Path
import sys

ui = Path(sys.argv[1]) / 'TMessagesProj/src/main/java/org/telegram/ui'


def replace_once(text, original, replacement):
    if text.count(original) != 1:
        raise RuntimeError(f'Unexpected Telegram revision near {original[:75]!r}')
    return text.replace(original, replacement, 1)


def after(text, anchor, addition):
    return replace_once(text, anchor, anchor + addition)


dialogs = ui / 'DialogsActivity.java'
text = dialogs.read_text()
text = after(text, '    private ViewPage[] viewPages;', '''
    public boolean usesSupergramRows() {
        return !onlySelect && communityId == 0 && searchString == null;
    }

    private void refreshSupergramRows() {
        if (viewPages == null) return;
        for (ViewPage page : viewPages) {
            if (page == null || page.listView == null) continue;
            page.listView.invalidate();
            for (int i = 0; i < page.listView.getChildCount(); i++) {
                View row = page.listView.getChildAt(i);
                if (row instanceof DialogCell) SupergramGlass.refreshRows(row);
            }
        }
    }
''')
text = after(text, '        ActionBarMenu menu = actionBar.createMenu();', '''
        if (usesSupergramRows() && folderId == 0) {
            org.telegram.ui.ActionBar.ActionBarMenuItem settingsButton =
                    menu.addItem(190909, R.drawable.outline_profile_settings);
            settingsButton.setContentDescription("Supergram. Удерживайте, чтобы скрыть или показать текст в списке чатов");
            settingsButton.setOnLongClickListener(view -> {
                SupergramGlass.setMasked(!SupergramGlass.masked());
                refreshSupergramRows();
                android.widget.Toast.makeText(view.getContext(), SupergramGlass.masked()
                        ? "Текст сообщений скрыт" : "Текст сообщений виден", android.widget.Toast.LENGTH_SHORT).show();
                return true;
            });
        }
''')
text = after(text, '            public void onItemClick(int id) {', '''
                if (id == 190909) {
                    presentFragment(new SupergramSettingsActivity());
                    return;
                }''')
text = after(text, '            viewPage.listView = new DialogsRecyclerView(context, viewPage);', '''
            if (usesSupergramRows()) {
                viewPage.listView.setBackground(new SupergramGlass.Backdrop());
            }''')
text = after(text, '    public void onResume() {\n        super.onResume();', '''
        if (usesSupergramRows()) refreshSupergramRows();''')
dialogs.write_text(text)

cell = ui / 'Cells/DialogCell.java'
text = cell.read_text()
text = after(text, 'package org.telegram.ui.Cells;', '\n\nimport org.telegram.ui.SupergramGlass;')
text = after(text, '    private DialogsActivity parentFragment;', '''
    private final Paint supergramPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private boolean supergramMask() {
        return isDialogCell && SupergramGlass.masked();
    }
''')
text = after(text, '        float cornersRadius = dp(8) * cornerProgress;', '''
        final boolean glassRow = isDialogCell && parentFragment != null && parentFragment.usesSupergramRows()
                && SupergramGlass.enabled() && rightFragmentOpenedProgress == 0;
        final boolean hidePreview = supergramMask();
        if (glassRow) {
            SupergramGlass.row(canvas, supergramPaint, getMeasuredWidth(), getMeasuredHeight(),
                    getIsPinned(), unreadCount > 0 && !isCounterMuted(), useSeparator,
                    dp(messagePaddingStart + (useForceThreeLines || SharedConfig.useThreeLinesLayout ? 6 : 4)));
        }
''')
text = replace_once(text, '            if (messageNameLayout != null && !isForumCell()) {', '''
            if (hidePreview) {
                SupergramGlass.mask(canvas, supergramPaint, getWidth(), dp(messagePaddingStart + 4),
                        messageTop, LocaleController.isRTL);
            }
            if (!hidePreview && messageNameLayout != null && !isForumCell()) {''')
text = replace_once(text, '''            if (messageLayout != null) {
                if (currentDialogFolderId != 0) {''', '''            if (!hidePreview && messageLayout != null) {
                if (currentDialogFolderId != 0) {''')
text = replace_once(text, '            if (buttonLayout != null) {\n                canvas.save();',
                    '            if (!hidePreview && buttonLayout != null) {\n                canvas.save();')
text = replace_once(text, '            if (thumbsCount > 0 && updateHelper.typingProgres != 1f) {',
                    '            if (!hidePreview && thumbsCount > 0 && updateHelper.typingProgres != 1f) {')
text = replace_once(text, '        if (useSeparator) {\n            int left;',
                    '        if (useSeparator && !glassRow) {\n            int left;')
text = replace_once(text, '        if (message == null || currentDialogFolderId != 0) {',
                    '        if (supergramMask() || message == null || currentDialogFolderId != 0) {')
text = replace_once(text, '            if (lastTopicMessageUnread && canvasButton != null && buttonLayout != null &&',
                    '            if (!supergramMask() && lastTopicMessageUnread && canvasButton != null && buttonLayout != null &&')
cell.write_text(text)

# Alpha is applied to the bubble drawable only. Text, links and attachments remain fully legible.
message = ui / 'Cells/ChatMessageCell.java'
text = message.read_text()
text = after(text, '''            float alphaInternal = this.alphaInternal;
            if (fromParent) {
                alphaInternal *= getAlpha();
            }
            if (hasSelectionOverlay()) {'''.split('            if (hasSelectionOverlay())')[0], '''            if (currentMessageObject != null && currentMessageObject.type == MessageObject.TYPE_TEXT) {
                alphaInternal *= org.telegram.ui.SupergramGlass.bubbleOpacity();
            }
''')
message.write_text(text)

blur = ui / 'Components/blur3/drawable/BlurredBackgroundDrawable.java'
text = blur.read_text()
text = after(text, '    private int themeGeneration = org.telegram.ui.ActionBar.ThemeBind.generation();',
             '\n    private int supergramGeneration = -1;')
text = replace_once(text, '        if (themeGeneration != generation) {',
                    '        if (themeGeneration != generation || supergramGeneration != org.telegram.ui.SupergramGlass.generation()) {')
text = replace_once(text, '        backgroundColor = colorProvider.getBackgroundColor();', '''
        supergramGeneration = org.telegram.ui.SupergramGlass.generation();
        backgroundColor = org.telegram.ui.SupergramGlass.frosted(colorProvider.getBackgroundColor());''')
blur.write_text(text)
