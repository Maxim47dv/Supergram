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
            org.telegram.ui.ActionBar.ActionBarMenuItem translateButton = menu.addItem(190912, R.drawable.msg_translate);
            translateButton.setContentDescription("Переводчик Supergram. Удерживайте для быстрых ответов");
            translateButton.setOnLongClickListener(view -> {
                SupergramPhrases.show(ChatActivity.this, chatActivityEnterView);
                return true;
            });
        }
''')
start = text.index('actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {')
needle = 'public void onItemClick(final int id) {'
position = text.index(needle, start) + len(needle)
text = text[:position] + '''
                if (id == 190914) {
                    SupergramPhrases.show(ChatActivity.this, chatActivityEnterView);
                    return;
                }
                if (id == 190915) {
                    SupergramTranslationWindow.showDraft(ChatActivity.this, chatActivityEnterView);
                    return;
                }
                if (id == 190912) {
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
needle = '    private void processSelectedOption(int option) {'
assert text.count(needle) == 1
text = text.replace(needle, needle + '''
        if (option == 190913) {
            SupergramTranslationWindow.showMessage(this, selectedObject);
            return;
        }
''')
needle = '            translateItem = headerItem.lazilyAddSubItem(translate, R.drawable.msg_translate, LocaleController.getString(R.string.TranslateMessage));'
assert text.count(needle) == 1
text = text.replace(needle, '''            if (chatMode == 0) {
                headerItem.lazilyAddSubItem(190914, R.drawable.ic_ab_reply, "Мои фразы");
                headerItem.lazilyAddSubItem(190915, R.drawable.msg_translate, "Перевести черновик");
            }
''' + needle)
chat.write_text(text)

library = root / 'TMessagesProj/build.gradle'
with library.open('a') as output:
    output.write("\ndependencies { implementation 'com.google.mlkit:translate:17.0.3'; implementation 'com.google.mlkit:language-id:17.0.6' }\n")
