"""Restrict only new automatic media loads. Leave Telegram's manual FileLoader,
active transfers, persisted per-network presets and pending storage queue untouched."""
from pathlib import Path
import sys


def integrate(text):
    def replace(old, new):
        nonlocal text
        if text.count(old) != 1:
            raise RuntimeError(f"DownloadController drifted at {old!r}")
        text = text.replace(old, new, 1)

    replace('    private int lastCheckMask = 0;',
            '    private boolean supergramWasPaused;\n    private int lastCheckMask = 0;')
    replace('            public void onReceive(Context context, Intent intent) {\n                checkAutodownloadSettings();',
            '            public void onReceive(Context context, Intent intent) {\n'
            '                SupergramMediaGuard.invalidate();\n                checkAutodownloadSettings();')
    anchor = '        IntentFilter filter = new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION);'
    replace(anchor, anchor + '\n        filter.addAction(android.os.PowerManager.ACTION_POWER_SAVE_MODE_CHANGED);'
            '\n        filter.addAction(Intent.ACTION_DEVICE_STORAGE_LOW);\n        filter.addAction(Intent.ACTION_DEVICE_STORAGE_OK);')
    replace('        if (currentMask == lastCheckMask) {\n            return;\n        }\n        lastCheckMask = currentMask;',
            '        boolean paused = SupergramMediaGuard.paused();\n'
            '        boolean reconsider = SupergramMediaPolicy.reconsider(lastCheckMask, currentMask, supergramWasPaused, paused);\n'
            '        supergramWasPaused = paused;\n        if (!reconsider) return;\n        lastCheckMask = currentMask;')
    # Do not modify canDownloadMedia(TLRPC.Message...), which marks the database
    # download queue. Deferred messages remain available when the last guard clears.
    for signature, value in (
        ('public boolean canDownloadMedia(MessageObject messageObject)', 'false'),
        ('public boolean canDownloadMedia(int type, long size)', 'false'),
        ('public int canDownloadMediaType(MessageObject messageObject)', '0'),
        ('public int canDownloadMediaType(MessageObject messageObject, long overrideSize)', '0'),
        ('public boolean canPreloadStories()', 'false'),
        ('protected void processDownloadObjects(int type, ArrayList<DownloadObject> objects)', ''),
        ('protected void newDownloadObjectsAvailable(int downloadMask)', ''),
    ):
        anchor = '    ' + signature + ' {'
        condition = 'SupergramMediaGuard.paused()'
        if '(MessageObject messageObject' in signature:
            condition = '(messageObject == null || messageObject.sponsoredMedia == null) && ' + condition
        replace(anchor, anchor + '\n        if (' + condition + ') return' + (' ' + value if value else '') + ';')
    return text


if __name__ == "__main__":
    path = Path(sys.argv[1]) / 'TMessagesProj/src/main/java/org/telegram/messenger/DownloadController.java'
    path.write_text(integrate(path.read_text()))
