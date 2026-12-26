"""Screen-specific changes against the pinned checkout. Fail on any upstream drift."""
from pathlib import Path
import sys

ui = Path(sys.argv[1]) / 'TMessagesProj/src/main/java/org/telegram/ui'
ios = 'org.telegram.ui.SupergramIos'
style = 'org.telegram.messenger.SupergramStyle'


def apply(name, *changes):
    path = ui / (name + '.java')
    text = path.read_text(encoding="utf-8")
    for old, new, *count in changes:
        expected = count[0] if count else 1
        found = text.count(old)
        if found != expected:
            raise RuntimeError(f'{name}: expected {expected} occurrences of {old!r}, found {found}')
        text = text.replace(old, new.replace('IosUI.', ios + '.').replace('StyleUI.', style + '.'))
    path.write_text(text, encoding="utf-8")


def icon(original, replacement, count=1):
    old = 'R.drawable.' + original
    return old, '(IosUI.enabled() ? R.drawable.sg_ios_' + replacement + ' : ' + old + ')', count


# Measure and draw with the same typeface. Keep native drag, badges and scroll-to-top.
apply('MainTabsActivity',
      ('tabsView.setMaxWidth(dp(328 +', 'tabsView.setMaxWidth(dp((IosUI.enabled() ? 396 : 328) +'),
      ('final GlassTabView view = tabs[index];', '''final GlassTabView view = tabs[index];
            if (IosUI.enabled()) {
                view.setFocusable(true);
                view.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            }'''))
apply('MainTabsLayout',
      ('Math.min(dp(320), maxTotalWidthForTabs)', 'IosUI.enabled() ? maxTotalWidthForTabs : Math.min(dp(320), maxTotalWidthForTabs)'),
      ('measureTabTexts(PASS_TEXT_SIZES_DP[pass]);', 'measureTabTexts(labelSize(pass));'),
      ('private void applyPassTextSize(int pass) {', '''private float labelSize(int pass) {
        if (!IosUI.enabled()) return PASS_TEXT_SIZES_DP[pass];
        return IosUI.scaled(this, pass == 2 ? 10f : 11f, pass == 2 ? 11f : 13f);
    }

    private void applyPassTextSize(int pass) {'''),
      ('final float textSizeDp = PASS_TEXT_SIZES_DP[pass];','final float textSizeDp = labelSize(pass);'))
apply('Components/glass/GlassTabView',
      ('textView.setTypeface(selected ? AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_EXTRA_BOLD) : AndroidUtilities.bold());',
       '''if (IosUI.enabled()) {
            super.setSelected(selected);
            textView.getPaint().setFakeBoldText(selected);
            textView.invalidate();
        } else {
            textView.setTypeface(selected ? AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_EXTRA_BOLD) : AndroidUtilities.bold());
        }'''),
      ('paintCounterBackground.setColor(ColorUtils.blendARGB(Theme.getColor(Theme.key_telegram_color),',
       'paintCounterBackground.setColor(ColorUtils.blendARGB(IosUI.enabled() ? IosUI.badge() : Theme.getColor(Theme.key_telegram_color),'),
      ('counter.setText(text, animated);','''counter.setText(text, animated);
        if (IosUI.enabled() && !selfMeasure) {
            setContentDescription(android.text.TextUtils.isEmpty(text) ? textView.getText() : textView.getText() + ", " + text);
        }'''))
apply('ActionBar/SimpleActionBar',
      ('ContextCompat.getDrawable(getContext(), resId).mutate()', 'ContextCompat.getDrawable(getContext(), IosUI.backIcon(resId)).mutate()', 2),
      ('searchField.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);','searchField.setGravity((IosUI.enabled() ? Gravity.START : Gravity.LEFT) | Gravity.CENTER_VERTICAL);'),
      ('searchField.setCursorColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));','searchField.setCursorColor(IosUI.enabled() ? IosUI.tint() : getThemedColor(Theme.key_windowBackgroundWhiteBlackText));'),
      ('searchLayout.addView(searchClearButton, LayoutHelper.createFrame(42, 42,','searchLayout.addView(searchClearButton, LayoutHelper.createFrame(IosUI.enabled() ? 46 : 42, IosUI.enabled() ? 46 : 42,'))
apply('Components/FragmentSearchField',
      icon('outline_search_1_24', 'search'),
      ('closeIcon.setVisibility(GONE);','''closeIcon.setVisibility(GONE);
        closeIcon.setContentDescription(LocaleController.getString(R.string.ClearButton));'''),
      ('addView(closeIcon, LayoutHelper.createFrame(24, 24, Gravity.CENTER_VERTICAL | (LocaleController.isRTL ? Gravity.LEFT : Gravity.RIGHT), 12, 0, 12, 0));',
       '''int clearSize = IosUI.enabled() ? 48 : 24;
        int inset = (48 - clearSize) / 2;
        addView(closeIcon, LayoutHelper.createFrame(clearSize, clearSize, Gravity.CENTER_VERTICAL | (LocaleController.isRTL ? Gravity.LEFT : Gravity.RIGHT), inset, 0, inset, 0));'''),
      ('editText.setHintTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText, 0.5f));',
       'editText.setHintTextColor(IosUI.enabled() ? getThemedColor(Theme.key_dialogSearchHint) : getThemedColor(Theme.key_windowBackgroundWhiteBlackText, 0.5f));'))
apply('Cells/DialogCell',
      ('final boolean drawBubble = isForumCell() || isFolderCell();','final boolean drawBubble = !IosUI.enabled() && (isForumCell() || isFolderCell());'),
      ('int nameTop = dp(useForceThreeLines || SharedConfig.useThreeLinesLayout ? 10 : 14);',
       'int nameTop = dp(useForceThreeLines || SharedConfig.useThreeLinesLayout ? 10 : IosUI.enabled() ? 12 : 14);'),
      ('timeTop = dp(16);','timeTop = dp(IosUI.enabled() ? 14 : 16);'))
apply('ChatActivity',
      ('menu.addItem(chat_menu_search, R.drawable.outline_header_search, themeDelegate)', 'menu.addItem(chat_menu_search, IosUI.enabled() ? R.drawable.sg_ios_search : R.drawable.outline_header_search, themeDelegate)'))
apply('Components/ChatAvatarContainer',
      ('titleTextView.setTextSizePx(dp(17.5f));','titleTextView.setTextSizePx(dp(IosUI.enabled() ? 17 : 17.5f));'),
      ('subtitleTextView.setTextSizePx(dp(13.5f));','subtitleTextView.setTextSizePx(dp(IosUI.enabled() ? 13 : 13.5f));'))
apply('Components/ChatActivityEnterView',
      ('messageEditText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18);',
       'messageEditText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, IosUI.enabled() ? IosUI.scaled(messageEditText, 17, 22) : 18);'))
apply('ContactsActivity', icon('outline_header_search', 'search'),
      ('listViewAdapter.setSectionLetterTextSize(17);','listViewAdapter.setSectionLetterTextSize(IosUI.enabled() ? 15 : 17);'))
apply('Cells/UserCell',
      ('nameTextView.setTextSize(15);','nameTextView.setTextSize(IosUI.enabled() ? 16 : 15);'),
      ('statusTextView.setTextSize(13);','statusTextView.setTextSize(IosUI.enabled() ? 14 : 13);'))
apply('CallLogActivity',
      ('otherItem = menu.addItem(10, R.drawable.ic_ab_other);','otherItem = menu.addItem(10, IosUI.enabled() ? R.drawable.sg_ios_more : R.drawable.ic_ab_other);'),
      ('row.video ? R.drawable.menu_videocall : R.drawable.menu_call_create_2_24','row.video ? R.drawable.menu_videocall : IosUI.enabled() ? R.drawable.sg_ios_calls : R.drawable.menu_call_create_2_24'),
      ('ThemeBind.colorFilter(imageView, Theme.key_telegram_color_text, PorterDuff.Mode.SRC_IN);','ThemeBind.colorFilter(imageView, IosUI.enabled() ? Theme.key_windowBackgroundWhiteBlueIcon : Theme.key_telegram_color_text, PorterDuff.Mode.SRC_IN);'))
apply('Cells/ProfileSearchCell',
      ('namePaint.setTextSize(dp(callCellStyle ? 15 : 16));','namePaint.setTextSize(dp(IosUI.enabled() ? 17 : callCellStyle ? 15 : 16));'),
      ('statusPaint.setTextSize(dp(callCellStyle ? 13f : 15));','statusPaint.setTextSize(dp(IosUI.enabled() ? 14 : callCellStyle ? 13f : 15));'))
apply('ProfileActivity',
      ('menu.addItem(search_button, R.drawable.outline_header_search)','menu.addItem(search_button, IosUI.enabled() ? R.drawable.sg_ios_search : R.drawable.outline_header_search)'),
      ('menu.addItem(call_item, R.drawable.call);','menu.addItem(call_item, IosUI.enabled() ? R.drawable.sg_ios_calls : R.drawable.call);'),
      ('menu.addItem(10, R.drawable.ic_ab_other, resourcesProvider)','menu.addItem(10, IosUI.enabled() ? R.drawable.sg_ios_more : R.drawable.ic_ab_other, resourcesProvider)'),
      ('nameTextView.setTextSizePx(dp(17.5f));','''nameTextView.setTextSizePx(dp(IosUI.enabled() ? 18 : 17.5f));
        if (IosUI.enabled() && android.os.Build.VERSION.SDK_INT >= 28) nameTextView.setAccessibilityHeading(true);'''),
      ('onlineTextView.setTextSizePx(dp(13.5f));','onlineTextView.setTextSizePx(dp(IosUI.enabled() ? 14 : 13.5f));'))
apply('SettingsActivity', icon('outline_header_search','search'), icon('ic_ab_other','more'),
      ('titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 22);','''titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, IosUI.enabled() ? 24 : 22);
        if (IosUI.enabled()) titleView.setLetterSpacing(-0.02f);'''),
      ('subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);','subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, IosUI.enabled() ? 14 : 13);',2))

# Retain the native pager and login callbacks. The original 320dp minimum overflowed small screens.
apply('IntroActivity',
      ('LayoutHelper.createFrame(ICON_WIDTH_DP, ICON_HEIGHT_DP, Gravity.CENTER)', 'LayoutHelper.createFrame(ICON_HEIGHT_DP, ICON_HEIGHT_DP, Gravity.CENTER)'),
      ('frameContainerView.addView(frameLayout2,', '''if (IosUI.enabled()) frameContainerView.setMinimumHeight(dp(600));
        frameContainerView.addView(frameLayout2,'''),
      ('if (size > dp(260)) {', '''if (IosUI.enabled()) {
                    super.onMeasure(MeasureSpec.makeMeasureSpec(StyleUI.welcomeWidth(size, dp(360)), MeasureSpec.EXACTLY), heightMeasureSpec);
                } else if (size > dp(260)) {'''),
      ('cellFlickerDrawable.draw(canvas, AndroidUtilities.rectTmp, getMeasuredHeight() / 2f, null);','''if (IosUI.enabled() || !IosUI.motion()) return;
                cellFlickerDrawable.draw(canvas, AndroidUtilities.rectTmp, getMeasuredHeight() / 2f, null);'''),
      ('startMessagingButton.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);','''startMessagingButton.setTextSize(TypedValue.COMPLEX_UNIT_DIP, IosUI.enabled() ? IosUI.scaled(startMessagingButton, 17, 20) : 15);'''),
      ('startMessagingButton.setPadding(dp(34), 0, dp(34), 0);','''int buttonInset = dp(IosUI.enabled() ? 14 : 34);
        startMessagingButton.setPadding(buttonInset, 0, buttonInset, 0);'''),
      ('headerTextView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 26);','''headerTextView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, IosUI.enabled() && position == 0 ? 30 : 26);
            if (IosUI.enabled()) headerTextView.setLetterSpacing(-0.025f);'''),
      ('startMessagingButtonBackground.setColors(new int[]{', 'startMessagingButtonBackground.setColors(IosUI.enabled() ? new int[]{StyleUI.FILL, StyleUI.FILL} : new int[]{',2))
apply('LoginActivity',
      ('titleView.setText(activityMode == MODE_CHANGE_PHONE_NUMBER ?', '''if (IosUI.enabled() && activityMode != MODE_CHANGE_PHONE_NUMBER) {
                titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
                titleView.setLetterSpacing(-0.02f);
                titleView.setText(getString(R.string.YourNumber));
            } else titleView.setText(activityMode == MODE_CHANGE_PHONE_NUMBER ?'''),
      ('subtitleView.setText(getString(activityMode == MODE_CHANGE_PHONE_NUMBER ? R.string.ChangePhoneHelp : R.string.StartText));\n            subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);',
       '''subtitleView.setText(getString(activityMode == MODE_CHANGE_PHONE_NUMBER ? R.string.ChangePhoneHelp : R.string.StartText));
            subtitleView.setTextSize(IosUI.enabled() ? TypedValue.COMPLEX_UNIT_SP : TypedValue.COMPLEX_UNIT_DIP, IosUI.enabled() ? 15 : 14);'''),
      ('codeField.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);','codeField.setTextSize(TypedValue.COMPLEX_UNIT_DIP, IosUI.enabled() ? 17 : 16);'),
      ('phoneField.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);','phoneField.setTextSize(TypedValue.COMPLEX_UNIT_DIP, IosUI.enabled() ? IosUI.scaled(phoneField, 17, 20) : 16);'))
apply('Components/OutlineTextContainerView',
      ('canvas.drawRoundRect(rect, AndroidUtilities.dp(8), AndroidUtilities.dp(8), outlinePaint);',
       '''int fieldRadius = AndroidUtilities.dp(IosUI.enabled() ? 14 : 8);
        canvas.drawRoundRect(rect, fieldRadius, fieldRadius, outlinePaint);'''))

# Only standard item sheets get a handle. Never add child views to custom sheet layouts.
apply('ActionBar/BottomSheet',
      ('titleView.setGravity(Gravity.CENTER_VERTICAL);','titleView.setGravity(IosUI.enabled() && customView == null ? Gravity.CENTER : Gravity.CENTER_VERTICAL);'),
      ('textView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);','textView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, IosUI.enabled() ? IosUI.scaled(textView, 17, 20) : 16);'),
      ('int topOffset = 0;\n        if (title != null) {','''int topOffset = 0;
        if (IosUI.enabled() && customView == null && items != null && applyTopPadding && canDismissWithSwipe()) {
            View handle = new View(getContext());
            handle.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            handle.setBackground(Theme.createRoundRectDrawable(dp(2), getThemedColor(Theme.key_divider)));
            containerView.addView(handle, LayoutHelper.createFrame(36, 4, Gravity.CENTER_HORIZONTAL | Gravity.TOP));
            topOffset = 12;
        }
        final int titleInset = topOffset;
        if (title != null) {'''),
      ('int topOffset = getMeasuredHeight();','int topOffset = getMeasuredHeight() + dp(titleInset);'),
      ('multipleLinesTitle ? ViewGroup.LayoutParams.WRAP_CONTENT : height));','multipleLinesTitle ? ViewGroup.LayoutParams.WRAP_CONTENT : height, Gravity.TOP, 0, titleInset, 0, 0));'))
apply('ActionBar/AlertDialog',
      ('titleTextView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20);','titleTextView.setTextSize(IosUI.enabled() ? TypedValue.COMPLEX_UNIT_SP : TypedValue.COMPLEX_UNIT_DIP, IosUI.enabled() ? 18 : 20);'),
      ('messageTextView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);','messageTextView.setTextSize(IosUI.enabled() ? TypedValue.COMPLEX_UNIT_SP : TypedValue.COMPLEX_UNIT_DIP, IosUI.enabled() ? 15 : 16);'),
      ('if (hasButtons) {\n            if (!verticalButtons) {','''if (hasButtons) {
            if (IosUI.enabled() && customView == null && neutralButtonText == null && negative2ButtonText == null) {
                verticalButtons = true;
            }
            if (!verticalButtons) {'''),
      ('LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 40, Gravity.FILL_HORIZONTAL)', 'LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, IosUI.enabled() ? 48 : 40, Gravity.FILL_HORIZONTAL)',4))

# Keep Telegram's fragment guards, nested scrolling, previews and predictive back.
apply('ActionBar/ActionBarLayout',
      ('dx >= AndroidUtilities.getPixelsInCM(0.4f, true) && Math.abs(dx) / 3 > dy',
       '''dx >= (IosUI.enabled() && startedTrackingX <= dp(24) ? android.view.ViewConfiguration.get(getContext()).getScaledTouchSlop() : AndroidUtilities.getPixelsInCM(0.4f, true)) && Math.abs(dx) / 3 > dy'''),
      ('float duration = preview && open ? 190.0f : 150.0f;', '''boolean slide = !preview && IosUI.enabled();
                    boolean reduce = slide && !IosUI.motion();
                    float duration = slide ? (reduce ? 1f : 285f) : preview && open ? 190.0f : 150.0f;'''),
      ('interpolated = decelerateInterpolator.getInterpolation(animationProgress);', 'interpolated = slide ? CubicBezierInterpolator.EASE_OUT_QUINT.getInterpolation(animationProgress) : decelerateInterpolator.getInterpolation(animationProgress);'),
      ('containerView.setAlpha(clampedInterpolated);','containerView.setAlpha(slide ? 1f : clampedInterpolated);'),
      ('containerViewBack.setAlpha(clampedReverseInterpolated);','containerViewBack.setAlpha(slide ? 1f : clampedReverseInterpolated);'),
      ('containerView.setTranslationX(dp(48) * (1.0f - interpolated));','containerView.setTranslationX((slide ? getWidth() : dp(48)) * (1.0f - interpolated));'),
      ('containerViewBack.setTranslationX(dp(48) * interpolated);','containerViewBack.setTranslationX((slide ? getWidth() : dp(48)) * interpolated);'),
      ('containerView.setTranslationX(48.0f);','containerView.setTranslationX(IosUI.enabled() ? getWidth() : 48.0f);'))
