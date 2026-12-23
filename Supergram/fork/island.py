"""Bind private per-thread marks and the optional iOS message appearance to Telegram."""
from pathlib import Path
import sys

ui = Path(sys.argv[1]) / 'TMessagesProj/src/main/java/org/telegram/ui'


def insert(text, anchor, code):
    if text.count(anchor) != 1:
        raise RuntimeError(f"Unexpected Telegram source near {anchor!r}")
    return text.replace(anchor, anchor + code, 1)


chat = ui / 'ChatActivity.java'
text = chat.read_text()
back = 'actionBar.setBackButtonDrawable(new BackDrawable(isReport()));'
if text.count(back) != 1:
    raise RuntimeError('Chat back button changed')
text = text.replace(back, 'actionBar.setBackButtonDrawable(isReport() ? new BackDrawable(true) : new SupergramViews.Chevron());')
text = insert(text, '    private long dialog_id;', '''
    private SupergramIsland supergramIsland;

    MessageObject supergramLoadedMessage(int id) {
        return messagesDict[0].get(id);
    }
''')
text = insert(text, '    public void onResume() {\n        super.onResume();', '''
        if (supergramIsland != null) supergramIsland.refresh();
        if (chatListView != null) chatListView.invalidateViews();''')
# The forum sidebar can change the active thread without rebuilding the header.
text = insert(text, '    public void updateTitle(boolean animated) {', '''
        if (supergramIsland != null) supergramIsland.refresh();''')
text = insert(text, '    public void onFragmentDestroy() {\n        super.onFragmentDestroy();', '''
        supergramIsland = null;''')
text = insert(text, '''        if (replyingMessageObject != null && markAsDeletedMessages.contains(replyingMessageObject.getId())) {
            replyingMessageObject = null;
            replyingQuote = null;
            fallbackFieldPanel();
        }''', '''
        if (supergramIsland != null && loadIndex == 0) supergramIsland.deleted(markAsDeletedMessages);
''')
anchor = '        final MessageObject message = selectedObject;'
start = text.index('    public void fillMessageMenu(')
text = text[:start] + insert(text[start:], anchor, '''
        if (supergramIsland != null && supergramIsland.canMark(message)) {
            icons.add(R.drawable.outline_saved_24);
            items.add(supergramIsland.book().find(message.getId()) == null ? "На Остров" : "Изменить метку");
            options.add(190917);
        }''')
text = insert(text, '    private void processSelectedOption(int option) {', '''
        if (option == 190917 && supergramIsland != null) {
            supergramIsland.choose(selectedObject);
            return;
        }''')
text = insert(text, '    public class ThemeDelegate implements Theme.ResourcesProvider, ChatActionCell.ThemeDelegate, MessagePreviewView.ResourcesDelegate {', '''
        public void drawSupergramMarker(android.graphics.Canvas canvas, android.graphics.Rect bounds,
                                        MessageObject message, float opacity) {
            if (supergramIsland != null) supergramIsland.marker(canvas, bounds, message, opacity);
        }''')
chat.write_text(text)

cell = ui / 'Cells/ChatMessageCell.java'
text = cell.read_text()
anchor = '''        if (currentMessageObject != null && currentMessageObject.isRoundVideo()) {
            currentBackgroundDrawable.setRoundingRadius(0);
        }
        canvas.restoreToCount(restoreCount);'''
if text.count(anchor) != 1:
    raise RuntimeError('Message background drawing changed')
text = text.replace(anchor, '''        if (drawBackground && currentPosition == null && currentBackgroundDrawable != null
                && currentMessageObject != null && currentMessageObject.type == MessageObject.TYPE_TEXT
                && resourcesProvider instanceof ChatActivity.ThemeDelegate) {
            ((ChatActivity.ThemeDelegate) resourcesProvider).drawSupergramMarker(canvas,
                    currentBackgroundDrawable.getBounds(), currentMessageObject, this.alphaInternal);
        }
''' + anchor)
cell.write_text(text)

drawable = ui / 'ActionBar/MessageDrawable.java'
text = drawable.read_text()
if text.count('SharedConfig.bubbleRadius') != 10:
    raise RuntimeError('Telegram bubble geometry changed')
text = text.replace('SharedConfig.bubbleRadius', 'org.telegram.ui.SupergramGlass.radius(SharedConfig.bubbleRadius)')
for name in ['getColor', 'getCurrentColor']:
    signature = f'    protected int {name}(int key) {{'
    text = insert(text, signature, f'''
        int color = supergramOriginal{name}(key);
        if (currentType == TYPE_PREVIEW || isCompact()) return color;
        return org.telegram.ui.SupergramGlass.bubbleColor(key, color);
    }}

    private int supergramOriginal{name}(int key) {{''')
drawable.write_text(text)
