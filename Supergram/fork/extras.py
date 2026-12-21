from pathlib import Path
import sys

root = Path(sys.argv[1])
java = root / 'TMessagesProj/src/main/java'

# The intro used an OpenGL Telegram animation, independent of the launcher icon.
intro = java / 'org/telegram/ui/IntroActivity.java'
text = intro.read_text()
start = text.index('        TextureView textureView = new TextureView(context);')
end = text.index('        viewPager = new ViewPager(context);', start)
text = text[:start] + '''        android.widget.ImageView supergramIntro = new android.widget.ImageView(context);
        supergramIntro.setImageResource(R.drawable.supergram_icon);
        supergramIntro.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        supergramIntro.setContentDescription("Supergram");
        android.graphics.drawable.GradientDrawable brandBackground = new android.graphics.drawable.GradientDrawable();
        brandBackground.setColor(android.graphics.Color.BLACK);
        brandBackground.setCornerRadius(dp(36));
        supergramIntro.setBackground(brandBackground);
        supergramIntro.setClipToOutline(true);
        frameLayout2.addView(supergramIntro, LayoutHelper.createFrame(ICON_WIDTH_DP, ICON_HEIGHT_DP, Gravity.CENTER));

''' + text[end:]
assert 'titles[0] = ssb;' in text
text = text.replace('titles[0] = ssb;', 'titles[0] = "Supergram";')
intro.write_text(text)
