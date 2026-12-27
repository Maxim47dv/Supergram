"""Check the prepared startup and connection-header resources before APK compilation."""
from pathlib import Path
import sys
import xml.etree.ElementTree as ET


def verify(root):
    main = root / 'TMessagesProj/src/main'
    for qualifier in ('values-v31', 'values-night'):
        theme = ET.parse(main / 'res' / qualifier / 'styles.xml').find("./style[@name='Theme.TMessages.Start']")
        assert theme is not None, qualifier
        icon = theme.find("item[@name='android:windowSplashScreenAnimatedIcon']")
        assert icon is not None and icon.text == '@drawable/supergram_icon', qualifier
        assert theme.find("item[@name='android:windowSplashScreenBackground']") is not None, qualifier
    icon = main / 'res/drawable-nodpi/supergram_icon.png'
    assert icon.read_bytes() == (Path(__file__).parent / 'assets/supergram_icon.png').read_bytes()

    stories = (main / 'java/org/telegram/ui/Stories/DialogStoriesCell.java').read_text(encoding='utf-8')
    assert 'telegramLogoView.setText("Supergram");' in stories
    assert 'telegramLogoView.setImageResource(R.drawable.telegram_logo_2)' not in stories
    assert 'LayoutHelper.createFrame(90, 22)' in stories
    assert 'telegramLogoView.setAlpha(logoAlpha);' in stories
    assert 'telegramLogoView.setVisibility(logoAlpha > 0 ? VISIBLE : GONE);' in stories
    assert stories.count('telegramLogoView.setTextColor(getTextLogoColor());') == 2
    assert 'LocaleController.getString(titleOverlayText, textId)' in stories
    assert 'animatorHasTitleText.setValue(hasOverlayText, true);' in stories
    assert 'textId == R.string.ConnectingToProxyWithDots' in stories
    locale = (main / 'java/org/telegram/messenger/LocaleController.java').read_text(encoding='utf-8')
    lookups = locale.split('private String getStringV2(', 1)[1]
    assert lookups.index('"AppName".equals(key)') < lookups.index('BuildVars.USE_CLOUD_STRINGS')
    assert 'return "Supergram";' in lookups[:lookups.index('BuildVars.USE_CLOUD_STRINGS')]
    print('Supergram startup and connection-brand checks passed')


if __name__ == '__main__':
    verify(Path(sys.argv[1]))
