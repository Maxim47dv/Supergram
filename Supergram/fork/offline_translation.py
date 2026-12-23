from pathlib import Path
import sys

root = Path(sys.argv[1])
java = root / 'TMessagesProj/src/main/java'
chat = java / 'org/telegram/ui/ChatActivity.java'
text = chat.read_text()
needle = '        ActionBarMenu menu = actionBar.createMenu();'
assert text.count(needle) == 1
text = text.replace(needle, needle + '''
        if (chatMode == 0) {
            supergramIsland = new SupergramIsland(ChatActivity.this, menu,
                    () -> SupergramTranslationWindow.show(ChatActivity.this, currentAccount, dialog_id, messages),
                    () -> SupergramPhrases.show(ChatActivity.this, chatActivityEnterView),
                    () -> SupergramTranslationWindow.showDraft(ChatActivity.this, chatActivityEnterView),
                    () -> { if (chatListView != null) chatListView.invalidateViews(); });
        }
''')
start = text.index('actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {')
position = text.index('                if (id == -1) {', start)
text = text[:position] + '''
                if (id == 190914) {
                    SupergramPhrases.show(ChatActivity.this, chatActivityEnterView);
                    return;
                }
                if (id == 190915) {
                    SupergramTranslationWindow.showDraft(ChatActivity.this, chatActivityEnterView);
                    return;
                }
                if (id == 190912 && supergramIsland != null) {
                    supergramIsland.tap();
                    return;
                }
                if (id == 190916 && supergramIsland != null) {
                    supergramIsland.show();
                    return;
                }
                if (id == 190918) {
                    SupergramTranslationWindow.show(ChatActivity.this, currentAccount, dialog_id, messages);
                    return;
                }
''' + text[position:]
start = text.index('    public void fillMessageMenu(')
needle = '        final MessageObject message = selectedObject;'
position = text.index(needle, start) + len(needle)
text = text[:position] + '''
        if (message != null && message.messageOwner != null && message.messageOwner.message != null
                && !message.messageOwner.message.trim().isEmpty()) {
            icons.add(R.drawable.msg_translate);
            items.add("Перевести в Supergram");
            options.add(190913);
        }
''' + text[position:]
# Run both Supergram actions inside the native switch. Telegram clears the
# selected message and dismisses the dimmed popup after the switch.
needle = '        boolean preserveDim = false;\n        switch (option) {'
assert text.count(needle) == 1
text = text.replace(needle, needle + '''
            case 190913:
                SupergramTranslationWindow.showMessage(this, selectedObject);
                break;
            case 190917:
                if (supergramIsland != null) supergramIsland.choose(selectedObject);
                break;
''')
needle = '            translateItem = headerItem.lazilyAddSubItem(translate, R.drawable.msg_translate, LocaleController.getString(R.string.TranslateMessage));'
assert text.count(needle) == 1
text = text.replace(needle, '''            if (chatMode == 0) {
                if (currentEncryptedChat == null && dialog_id != UserObject.VERIFY) {
                    headerItem.lazilyAddSubItem(190916, R.drawable.outline_saved_24, "Остров чата");
                }
                headerItem.lazilyAddSubItem(190918, R.drawable.msg_translate, "Переводчик Supergram");
                headerItem.lazilyAddSubItem(190914, R.drawable.ic_ab_reply, "Мои фразы");
                headerItem.lazilyAddSubItem(190915, R.drawable.msg_translate, "Перевести черновик");
            }
''' + needle)
chat.write_text(text)

library = root / 'TMessagesProj/build.gradle'
with library.open('a') as output:
    output.write("\ndependencies { implementation 'com.google.mlkit:translate:17.0.3'; implementation 'com.google.mlkit:language-id:17.0.6' }\n")
