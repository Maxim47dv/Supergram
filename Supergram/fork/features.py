from pathlib import Path
import sys

root = Path(sys.argv[1])
java = root / 'TMessagesProj/src/main/java'
dialogs=java/'org/telegram/ui/DialogsActivity.java'
text=dialogs.read_text()
needle='ssb.setSpan(new ImageSpan(logoDrawable), 0, ssb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);'
assert text.count(needle)==1,'Upstream header logo changed'
text=text.replace(needle,'// Supergram uses a text title instead of the Telegram wordmark image.')
text=text.replace('new SpannableStringBuilder(getString(R.string.AppName))','new SpannableStringBuilder("Supergram")')
dialogs.write_text(text)
sender=java/'org/telegram/messenger/SendMessagesHelper.java'
text=sender.read_text()
needle='public void sendMessage(SendMessageParams sendMessageParams) {'
assert text.count(needle)==1
text=text.replace(needle,needle+'''
        // Only plain new outgoing text is transformed; media and entity offsets stay intact.
        if (sendMessageParams.retryMessageObject == null && sendMessageParams.message != null
                && sendMessageParams.photo == null && sendMessageParams.document == null
                && (sendMessageParams.entities == null || sendMessageParams.entities.isEmpty())) {
            sendMessageParams.message = SupergramPlugins.transform(sendMessageParams.message);
        }
        if (SupergramPlugins.option("no_link_preview") && sendMessageParams.message != null) {
            sendMessageParams.searchLinks = false;
            sendMessageParams.webPage = null;
            sendMessageParams.mediaWebPage = null;
        }
''')
sender.write_text(text)
library=root/'TMessagesProj/build.gradle'
with library.open('a') as f:
    f.write("\ndependencies { testImplementation 'junit:junit:4.13.2'; testImplementation 'org.json:json:20240303' }\n")
# Brand the phone-entry screen with the same artwork as the launcher.
login=java/'org/telegram/ui/LoginActivity.java'
text=login.read_text()
needle='''        public PhoneView(Context context) {
            super(context);

            setOrientation(VERTICAL);
            setGravity(Gravity.CENTER);'''
assert text.count(needle)==1, 'PhoneView constructor changed'
text=text.replace(needle,needle+'''

            if (activityMode != MODE_CHANGE_PHONE_NUMBER) {
                ImageView supergramLogo = new ImageView(context);
                supergramLogo.setImageResource(R.drawable.supergram_icon);
                supergramLogo.setScaleType(ImageView.ScaleType.FIT_CENTER);
                supergramLogo.setContentDescription("Supergram");
                android.graphics.drawable.GradientDrawable logoBackground = new android.graphics.drawable.GradientDrawable();
                logoBackground.setColor(android.graphics.Color.BLACK);
                logoBackground.setCornerRadius(dp(18));
                supergramLogo.setBackground(logoBackground);
                supergramLogo.setClipToOutline(true);
                addView(supergramLogo, LayoutHelper.createLinear(64, 64, Gravity.CENTER_HORIZONTAL, 0, 0, 0, 16));
            }
''')
needle='titleView.setText(getString(activityMode == MODE_CHANGE_PHONE_NUMBER ? R.string.ChangePhoneNewNumber : R.string.YourNumber));'
assert text.count(needle)==1
text=text.replace(needle,'titleView.setText(activityMode == MODE_CHANGE_PHONE_NUMBER ? getString(R.string.ChangePhoneNewNumber) : "Supergram · " + getString(R.string.YourNumber));')
login.write_text(text)
