package org.telegram.ui;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.R;
import org.telegram.messenger.SupergramStyle;
import org.telegram.ui.ActionBar.Theme;

/** iOS-inspired presentation, implemented with Android resources. */
public final class SupergramIos {
    private SupergramIos() {}
    public static boolean enabled() { return ApplicationLoader.applicationContext != null && SupergramGlass.ios(); }
    private static boolean dark() { return Theme.getActiveTheme() != null && Theme.isCurrentThemeDark(); }
    public static int tint() { return dark() ? 0xFF409CFF : 0xFF0067D9; }
    private static int paper() { return dark() ? 0xFF1C1C1E : 0xFFFFFFFF; }
    private static int base() { return dark() ? 0xFF000000 : 0xFFF2F2F7; }
    private static int ink() { return dark() ? 0xFFF5F5F7 : 0xFF151517; }
    public static boolean motion() {
        return org.telegram.messenger.SharedConfig.animationsEnabled()
                && (android.os.Build.VERSION.SDK_INT < 26 || android.animation.ValueAnimator.areAnimatorsEnabled());
    }

    /** Fixed toolbar slots can grow only up to the space reserved for the label. */
    public static float scaled(android.view.View view, float dp, float limit) {
        float scale = view.getResources().getConfiguration().fontScale;
        return SupergramStyle.scaled(scale, dp, limit);
    }

    public static int badge() {
        return org.telegram.messenger.SupergramStyle.BADGE;
    }

    private static int muted() { return dark() ? SupergramStyle.DARK_SECONDARY : SupergramStyle.LIGHT_SECONDARY; }
    public static int backIcon(int original) {
        return enabled() && original == R.drawable.ic_ab_back ? R.drawable.sg_ios_back : original;
    }
    public static int attachmentIcon(int original) { return enabled() ? R.drawable.sg_ios_plus : original; }
    public static int sendIcon(int original) { return enabled() ? R.drawable.sg_ios_send : original; }
    public static int color(int key, int original) {
        if (!enabled() || Theme.getActiveTheme() == null || (original >>> 24) == 0) return original;
        if (key == Theme.key_windowBackgroundWhite
                || key == Theme.key_dialogBackground
                || key == Theme.key_actionBarDefault
                || key == Theme.key_actionBarDefaultArchived
                || key == Theme.key_actionBarDefaultSubmenuBackground
                || key == Theme.key_actionBarActionModeDefault
                || key == Theme.key_chat_messagePanelBackground
                || key == Theme.key_chats_menuBackground) return paper();
        if (key == Theme.key_graySection
                || key == Theme.key_windowBackgroundGray
                || key == Theme.key_dialogBackgroundGray) return base();
        if (key == Theme.key_windowBackgroundWhiteBlackText
                || key == Theme.key_actionBarDefaultTitle
                || key == Theme.key_actionBarDefaultArchivedTitle
                || key == Theme.key_dialogTextBlack
                || key == Theme.key_chats_name
                || key == Theme.key_chats_nameArchived
                || key == Theme.key_chats_menuName
                || key == Theme.key_chats_menuItemText
                || key == Theme.key_telegram_color_dialogsLogo
                || key == Theme.key_chat_messagePanelText
                || key == Theme.key_actionBarDefaultSearch
                || key == Theme.key_dialogSearchText
                || key == Theme.key_actionBarDefaultSubmenuItem) return ink();
        if (key == Theme.key_graySectionText
                || key == Theme.key_dialogTextGray2
                || key == Theme.key_chats_message_threeLines
                || key == Theme.key_windowBackgroundWhiteHintText
                || key == Theme.key_windowBackgroundWhiteGrayText4
                || key == Theme.key_actionBarDefaultSubtitle
                || key == Theme.key_chats_message
                || key == Theme.key_chats_messageArchived
                || key == Theme.key_chats_date
                || key == Theme.key_windowBackgroundWhiteGrayText
                || key == Theme.key_windowBackgroundWhiteGrayText2
                || key == Theme.key_dialogTextGray
                || key == Theme.key_dialogSearchHint
                || key == Theme.key_actionBarDefaultSearchPlaceholder
                || key == Theme.key_chat_messagePanelHint
                || key == Theme.key_glass_tabUnselected
                || key == Theme.key_dialogSearchIcon
                || key == Theme.key_windowBackgroundWhiteGrayIcon) return muted();
        if (key == Theme.key_dialogSearchBackground) return dark() ? 0xFF2C2C2E : 0xFFE9E9EF;
        if (key == Theme.key_divider
                || key == Theme.key_dialogGrayLine
                || key == Theme.key_actionBarDefaultSubmenuSeparator) return dark() ? 0xFF38383A : 0xFFD8D8DE;
        if (key == Theme.key_listSelector
                || key == Theme.key_actionBarDefaultSelector
                || key == Theme.key_dialogButtonSelector) return dark() ? 0x22409CFF : 0x180067D9;
        // Filled controls have white glyphs even in dark mode. Keep their blue deep enough.
        if (key == Theme.key_dialogFloatingButton
                || key == Theme.key_chats_actionBackground
                || key == Theme.key_checkbox
                || key == Theme.key_checkboxSquareBackground
                || key == Theme.key_chats_unreadCounter) return org.telegram.messenger.SupergramStyle.FILL;
        if (key == Theme.key_chats_unreadCounterMuted) return 0xFF686872;
        if (key == Theme.key_actionBarDefaultIcon
                || key == Theme.key_actionBarDefaultArchivedIcon
                || key == Theme.key_glass_defaultIcon
                || key == Theme.key_glass_tabSelected
                || key == Theme.key_glass_tabSelectedText
                || key == Theme.key_actionBarTabActiveText
                || key == Theme.key_actionBarTabLine
                || key == Theme.key_windowBackgroundWhiteBlueText
                || key == Theme.key_windowBackgroundWhiteBlueText2
                || key == Theme.key_windowBackgroundWhiteBlueText3
                || key == Theme.key_windowBackgroundWhiteBlueText4
                || key == Theme.key_windowBackgroundWhiteBlueText5
                || key == Theme.key_windowBackgroundWhiteBlueText6
                || key == Theme.key_windowBackgroundWhiteBlueText7
                || key == Theme.key_windowBackgroundWhiteBlueIcon
                || key == Theme.key_windowBackgroundWhiteLinkText
                || key == Theme.key_dialogTextLink
                || key == Theme.key_dialogButton
                || key == Theme.key_dialogTextBlue
                || key == Theme.key_windowBackgroundWhiteInputFieldActivated
                || key == Theme.key_dialogInputFieldActivated
                || key == Theme.key_chat_messagePanelIcons
                || key == Theme.key_chat_messagePanelSend
                || key == Theme.key_chat_messagePanelCursor
                || key == Theme.key_chat_attachActiveTab
                || key == Theme.key_groupcreate_cursor
                || key == Theme.key_profile_tabSelectedText
                || key == Theme.key_profile_tabSelectedLine) return tint();
        if (key == Theme.key_switchTrackChecked
                || key == Theme.key_switchTrackBlueChecked
                || key == Theme.key_switch2TrackChecked) return dark() ? 0xFF30D158 : 0xFF34C759;
        if (key == Theme.key_switchTrack
                || key == Theme.key_switchTrackBlue
                || key == Theme.key_switch2Track) return dark() ? 0xFF48484A : 0xFFE5E5EA;
        if (key == Theme.key_switchTrackBlueThumb
                || key == Theme.key_switchTrackBlueThumbChecked
                || key == Theme.key_dialogFloatingIcon
                || key == Theme.key_chats_actionIcon
                || key == Theme.key_chats_unreadCounterText
                || key == Theme.key_checkboxCheck) return 0xFFFFFFFF;
        return original;
    }
}
