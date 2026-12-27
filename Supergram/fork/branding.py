"""Correct only the startup and connection-transition branding on pinned upstream."""
from pathlib import Path
import sys


def replace_once(text, old, new):
    if text.count(old) != 1:
        raise RuntimeError(f'Unexpected upstream branding anchor: {old[:90]}')
    return text.replace(old, new)


def apply(root):
    main = root / 'TMessagesProj/src/main'
    # Android 12+ uses the explicit starting-window drawable, not the launcher icon.
    # The existing square artwork has its plane inside Android's central safe circle.
    for qualifier in ('values-v31', 'values-night'):
        styles = main / 'res' / qualifier / 'styles.xml'
        text = styles.read_text(encoding='utf-8')
        styles.write_text(replace_once(text,
            '<item name="android:windowSplashScreenAnimatedIcon">@drawable/tg_splash_320</item>',
            '<item name="android:windowSplashScreenAnimatedIcon">@drawable/supergram_icon</item>'), encoding='utf-8')

    # The Stories header has its own wordmark, crossfaded on connection transitions.
    # Keep the existing 90x22dp frame, position, tint, alpha and status animation.
    stories = main / 'java/org/telegram/ui/Stories/DialogStoriesCell.java'
    text = stories.read_text(encoding='utf-8')
    text = replace_once(text, 'ImageView telegramLogoView;', 'TextView telegramLogoView;')
    text = replace_once(text, '''        telegramLogoView = new ImageView(context);
        telegramLogoView.setContentDescription(getString(R.string.AppName));
        telegramLogoView.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        telegramLogoView.setImageResource(R.drawable.telegram_logo_2);''', '''        telegramLogoView = new TextView(context);
        telegramLogoView.setText("Supergram");
        telegramLogoView.setContentDescription("Supergram");
        telegramLogoView.setTypeface(AndroidUtilities.bold());
        telegramLogoView.setSingleLine(true);
        telegramLogoView.setIncludeFontPadding(false);
        telegramLogoView.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
        telegramLogoView.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 18);
        float brandWidth = telegramLogoView.getPaint().measureText("Supergram");
        if (brandWidth > dp(88)) {
            telegramLogoView.setTextScaleX(dp(88) / brandWidth);
        }''')
    old_tint = 'telegramLogoView.setColorFilter(getTextLogoColor(), PorterDuff.Mode.MULTIPLY);'
    if text.count(old_tint) != 2:
        raise RuntimeError('Unexpected Stories wordmark tint anchors')
    text = text.replace(old_tint, 'telegramLogoView.setTextColor(getTextLogoColor());')
    assert 'telegramLogoView.setImageResource(R.drawable.telegram_logo_2)' not in text
    stories.write_text(text, encoding='utf-8')

    # Downloaded language packs take precedence over packaged XML. The app's own
    # name is a brand, not a translatable status. Preserve every other string.
    locale = main / 'java/org/telegram/messenger/LocaleController.java'
    text = locale.read_text(encoding='utf-8')
    anchor = 'private String getStringV2(String key, @StringRes int stringRes, String fallback) {'
    text = replace_once(text, anchor, anchor + '''
        if (stringRes == R.string.AppName || stringRes == R.string.AppNameBeta
                || "AppName".equals(key) || "AppNameBeta".equals(key)) {
            return "Supergram";
        }''')
    locale.write_text(text, encoding='utf-8')


if __name__ == '__main__':
    apply(Path(sys.argv[1]))
