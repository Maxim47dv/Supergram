"""Correct only the startup and connection-transition branding on pinned upstream."""
from pathlib import Path
import sys
import shutil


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

    # Use the original ImageView and geometry, but replace both the explicit
    # Stories wordmark and the legacy fallback resource itself. This keeps the
    # original tint, translations, layout and crossfade with the state text.
    artwork = Path(__file__).parent / 'assets/supergram_wordmark.xml'
    drawable = main / 'res/drawable'
    legacy = list((main / 'res').glob('drawable*/telegram_logo_2.xml'))
    if not legacy:
        raise RuntimeError('Missing upstream wordmark drawable')
    for path in legacy:
        shutil.copyfile(artwork, path)
    shutil.copyfile(artwork, drawable / 'supergram_wordmark.xml')
    # The smaller onboarding compatibility wordmark is dead in the ordinary
    # UI, but keeping it branded too makes fallback rendering safe.
    compact = artwork.read_text(encoding='utf-8').replace('android:width="90dp"', 'android:width="83dp"').replace('android:height="20.408922dp"', 'android:height="19dp"')
    for path in (main / 'res').glob('drawable*/telegram_logo.xml'):
        path.write_text(compact, encoding='utf-8')

    stories = main / 'java/org/telegram/ui/Stories/DialogStoriesCell.java'
    text = stories.read_text(encoding='utf-8')
    text = replace_once(text, 'telegramLogoView.setContentDescription(getString(R.string.AppName));',
        'telegramLogoView.setContentDescription("Supergram");')
    text = replace_once(text, 'telegramLogoView.setImageResource(R.drawable.telegram_logo_2);',
        'telegramLogoView.setImageResource(R.drawable.supergram_wordmark);')
    # The overlapping animated title also reads localized text. Normalize a
    # legacy brand-only value just before it can become visible, and otherwise
    # preserve the localized value, spans and dots exactly.
    normalize = 'org.telegram.messenger.SupergramBranding.headerTitle'
    text = replace_once(text, '        if (!hasOverlayText) {\n            titleView.setText(currentTitle, animated && !LocaleController.isRTL);',
        '        currentTitle = ' + normalize + '(currentTitle);\n        if (!hasOverlayText) {\n            titleView.setText(currentTitle, animated && !LocaleController.isRTL);')
    text = replace_once(text, 'CharSequence textToSet = title;\n//',
        'CharSequence textToSet = ' + normalize + '(title);\n//')
    stories.write_text(text, encoding='utf-8')

    # Main action bar also renders the four connection overlay states. Do not
    # touch lastTitle (it can be a chat title) or any unrelated text overlays.
    actionbar = main / 'java/org/telegram/ui/ActionBar/ActionBar.java'
    text = actionbar.read_text(encoding='utf-8')
    anchor = '        CharSequence textToSet = title != null ? LocaleController.getString(title, titleId) : lastTitle;'
    text = replace_once(text, anchor, anchor + '\n' + '\n'.join([
        '        if (title != null && (titleId == R.string.WaitingForNetwork || titleId == R.string.Updating',
        '                || titleId == R.string.ConnectingToProxyWithDots || titleId == R.string.Connecting)) {',
        '            textToSet = ' + normalize + '(textToSet);',
        '        }']))
    actionbar.write_text(text, encoding='utf-8')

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
