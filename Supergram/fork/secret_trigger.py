"""Add the invisible ten-tap recognizer AFTER the ordinary v0.19 gear hook."""
from pathlib import Path
import sys


def integrate(source):
    def after(anchor, extra):
        nonlocal source
        if source.count(anchor) != 1:
            raise RuntimeError(f"Unexpected DialogsActivity secret-gesture anchor: {anchor!r}")
        source = source.replace(anchor, anchor + extra, 1)

    after("    private ViewPage[] viewPages;", "\n    private SupergramGearGesture supergramGearGesture;")
    after("            settingsButton.setContentDescription(\"Supergram. Удерживайте, чтобы скрыть или показать текст в списке чатов\");",
          "\n            if (supergramGearGesture != null) supergramGearGesture.cancel();"
          "\n            supergramGearGesture = new SupergramGearGesture(settingsButton, this);")
    after("            settingsButton.setOnLongClickListener(view -> {", "\n                supergramGearGesture.cancel();")
    after("    public void onPause() {\n        super.onPause();", "\n        if (supergramGearGesture != null) supergramGearGesture.cancel();")
    after("    public void onFragmentDestroy() {",
          "\n        if (supergramGearGesture != null) { supergramGearGesture.cancel(); supergramGearGesture = null; }")
    return source


if __name__ == "__main__":
    path = Path(sys.argv[1]) / "TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java"
    path.write_text(integrate(path.read_text()))
