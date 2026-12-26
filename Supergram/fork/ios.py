from pathlib import Path
import sys
ui=Path(sys.argv[1])/'TMessagesProj/src/main/java/org/telegram/ui'
def patch(file, changes):
    path=ui/file
    text=path.read_text(encoding='utf-8')
    for old,new in changes:
        if text.count(old)!=1:
            raise RuntimeError(f'{file}: expected one anchor {old[:90]!r}, got {text.count(old)}')
        text=text.replace(old,new,1)
    path.write_text(text,encoding='utf-8')
patch('ActionBar/Theme.java',[
 ('            return provider.getColor(key);\n        }\n        return getColor(key);','            return org.telegram.ui.SupergramIos.color(key, provider.getColor(key));\n        }\n        return getColor(key);'),
 ('        return getColorFromTable(currentColors, key, isDefault);\n    }','        return org.telegram.ui.SupergramIos.color(key, getColorFromTable(currentColors, key, isDefault));\n    }')])
patch('ActionBar/ActionBar.java',[('        backButtonImageView.setImageResource(resource);','        backButtonImageView.setImageResource(org.telegram.ui.SupergramIos.backIcon(resource));')])
patch('Components/ChatActivityEnterView.java',[
 ('attachButton.setImageResource(R.drawable.msg_input_attach2);','attachButton.setImageResource(org.telegram.ui.SupergramIos.attachmentIcon(R.drawable.msg_input_attach2));'),
 ('isInScheduleMode() ? R.drawable.input_schedule : R.drawable.send_plane_24, resourcesProvider, true)','isInScheduleMode() ? R.drawable.input_schedule : org.telegram.ui.SupergramIos.sendIcon(R.drawable.send_plane_24), resourcesProvider, true)')])
patch('Components/glass/GlassTabView.java',[
 ('        textView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);','        textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, org.telegram.ui.SupergramIos.enabled() ? 11f : 12f);'),
 ('        textView.setTypeface(AndroidUtilities.bold());','        textView.setTypeface(org.telegram.ui.SupergramIos.enabled() ? android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL) : AndroidUtilities.bold());'),
 ('        if (tabAnimation.iconStatic != -1) {','''        if (org.telegram.ui.SupergramIos.enabled()) {
            int icon = 0;
            switch (tabAnimation) {
                case CONTACTS: icon = R.drawable.sg_ios_contacts; break;
                case CALLS: icon = R.drawable.sg_ios_calls; break;
                case CHATS: icon = R.drawable.sg_ios_chats; break;
                case SETTINGS: icon = R.drawable.sg_ios_settings; break;
            }
            if (icon != 0) {
                imageView.setImageResource(icon);
                applyColors();
                return;
            }
        }
        if (tabAnimation.iconStatic != -1) {''')])
patch('Components/FragmentSearchField.java',[
 ('editText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);','editText.setTextSize(TypedValue.COMPLEX_UNIT_SP, org.telegram.ui.SupergramIos.enabled() ? 17 : 15);'),
 ('drawable.setRadius(dp(20));','drawable.setRadius(dp(org.telegram.ui.SupergramIos.enabled() ? 13 : 20));'),
 ('Theme.createRoundRectDrawableShadowed(dp(20),','Theme.createRoundRectDrawableShadowed(dp(org.telegram.ui.SupergramIos.enabled() ? 13 : 20),'),
 ('Theme.createRoundRectDrawable(dp(20), isWhiteBackground','Theme.createRoundRectDrawable(dp(org.telegram.ui.SupergramIos.enabled() ? 13 : 20), isWhiteBackground')])
patch('DialogsActivity.java', [
    ('menu.addItem(0, R.drawable.outline_header_search)', 'menu.addItem(0, org.telegram.ui.SupergramIos.enabled() ? R.drawable.sg_ios_search : R.drawable.outline_header_search)'),
    ('menu.addItem(4, R.drawable.ic_ab_other)', 'menu.addItem(4, org.telegram.ui.SupergramIos.enabled() ? R.drawable.sg_ios_more : R.drawable.ic_ab_other)'),
    ('floatingButton3.setImageResource(R.drawable.filled_fab_compose_32);', 'floatingButton3.setImageResource(org.telegram.ui.SupergramIos.enabled() ? R.drawable.sg_ios_compose : R.drawable.filled_fab_compose_32);'),
])
patch('ActionBar/AlertDialog.java', [
    ('titleTextView.setGravity((topAnimationIsNew ? Gravity.CENTER_HORIZONTAL : LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP);', 'titleTextView.setGravity((topAnimationIsNew || org.telegram.ui.SupergramIos.enabled() ? Gravity.CENTER_HORIZONTAL : LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP);'),
    ('messageTextView.setGravity((topAnimationIsNew ? Gravity.CENTER_HORIZONTAL : LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP);', 'messageTextView.setGravity((topAnimationIsNew || org.telegram.ui.SupergramIos.enabled() ? Gravity.CENTER_HORIZONTAL : LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.TOP);'),
    ('float rad = dp(12);', 'float rad = dp(org.telegram.ui.SupergramIos.enabled() ? 22 : 12);'),
])

patch('Components/Switch.java', [
    ('        int width = AndroidUtilities.dp(31);', '        if (org.telegram.ui.SupergramIos.enabled() && overrideColorProgress == 0\n                && iconDrawable == null && getMeasuredWidth() >= AndroidUtilities.dp(38)\n                && getMeasuredHeight() >= AndroidUtilities.dp(28)) {\n            final float w = Math.min(getMeasuredWidth() - AndroidUtilities.dp(4), AndroidUtilities.dp(48));\n            final float h = AndroidUtilities.dp(26);\n            final float left = (getMeasuredWidth() - w) / 2f;\n            final float top = (getMeasuredHeight() - h) / 2f;\n            final int off = processColor(Theme.getColor(trackColorKey, resourcesProvider));\n            final int on = processColor(Theme.getColor(trackCheckedColorKey, resourcesProvider));\n            paint.setColor(androidx.core.graphics.ColorUtils.blendARGB(off, on, progress));\n            canvas.drawRoundRect(left, top, left + w, top + h, h / 2f, h / 2f, paint);\n            final float thumbX = left + h / 2f + (w - h) * progress;\n            paint.setColor(android.graphics.Color.WHITE);\n            canvas.drawCircle(thumbX, top + h / 2f, h / 2f - AndroidUtilities.dp(2), paint);\n            return;\n        }\n        int width = AndroidUtilities.dp(31);')
])

print('Installed iOS-inspired application-wide theme, navigation and composer hooks')
