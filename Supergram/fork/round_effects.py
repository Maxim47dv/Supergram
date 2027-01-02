"""Render local effects in the ordinary square camera stream, before progressive upload."""
from pathlib import Path
import sys

java = Path(sys.argv[1]) / "TMessagesProj/src/main/java/org/telegram"


def patch(path, changes):
    source = java / path
    text = source.read_text()
    for before, after in changes:
        if text.count(before) != 1:
            raise RuntimeError(f"{path}: unexpected camera source at {before[:65]}")
        text = text.replace(before, after, 1)
    source.write_text(text)


patch("ui/Components/InstantCameraView2.java", [
    ('''/** Only the circle and one camera, no display metadata: a secret chat, or the server hasn't enabled them. Read once per recording. */''',
     '''// Keep secret chats plain. In compatibility mode compose the pixels before upload.
    private boolean supergramLocal;'''),
    ('''plainRound = secretChat || !MessagesController.getInstance(currentAccount).config.roundVideoEffectsEnabled.get();''',
     '''plainRound = secretChat;
        supergramLocal = org.telegram.messenger.SupergramRoundFrame.useLocalEffects(secretChat,
                UserConfig.getInstance(currentAccount).isPremium(),
                MessagesController.getInstance(currentAccount).config.roundVideoEffectsEnabled.get());'''),
    ('''.setDisplayMetadataEnabled(!plainRound)''',
     '''.setDisplayMetadataEnabled(!plainRound && !supergramLocal)
                .setSupergramLocalEffects(supergramLocal)'''),
    ('''private void resetDual() {''',
     '''private float pipDistance() {
        return supergramLocal ? 0.30f : PIP_DIST;
    }

    private void resetDual() {'''),
    ('''pipX = cornerX(0, PIP_DIST);
        pipY = cornerY(0, PIP_DIST);''',
     '''pipX = cornerX(0, pipDistance());
        pipY = cornerY(0, pipDistance());'''),
    ('''cornerX(pipCorner, PIP_DIST), ty = cornerY(pipCorner, PIP_DIST);''',
     '''cornerX(pipCorner, pipDistance()), ty = cornerY(pipCorner, pipDistance());'''),
    ('''session.setDualPip(out, cx, cy, rad, 1f, swapK);''',
     '''// A normal video note is clipped at radius 0.5 on the recipient's device.
        final float scale = supergramLocal ? org.telegram.messenger.SupergramRoundFrame.fit(cx, cy, rad) : 1f;
        final float shownX = scale == 1f ? cx : .5f + (cx - .5f) * scale;
        final float shownY = scale == 1f ? cy : .5f + (cy - .5f) * scale;
        session.setDualPip(out, shownX, shownY, rad, 1f, swapK);'''),
    ('''pipShownX = cx;
        pipShownY = cy;''',
     '''pipShownX = shownX;
        pipShownY = shownY;'''),
])

patch("utils/recorder/round/RoundVideoSession.java", [
    ('''private boolean displayMetadata;''',
     '''private boolean displayMetadata;
        private boolean supergramLocal;

        public @NonNull Builder setSupergramLocalEffects(boolean enabled) {
            supergramLocal = enabled;
            return this;
        }'''),
    ('''cameraController.setDisplay(displayState, displayLog);
        }''',
     '''cameraController.setDisplay(displayState, displayLog);
        } else if (builder.supergramLocal) {
            cameraController.supergramLocal = true;
        }'''),
])

patch("utils/recorder/round/RoundVideoCameraController.java", [
    ('''return frameHeight > outputSize;''',
     '''return frameHeight > outputSize || (supergramLocal && frameHeight == outputSize);'''),
    ('''private RoundVideoDisplayState displayState;''',
     '''boolean supergramLocal;
    private RoundVideoDisplayState displayState;'''),
    ('''glProcessor.setShapeRadii(shapeRadii);''',
     '''glProcessor.supergramLocal = supergramLocal;
            glProcessor.setShapeRadii(shapeRadii);'''),
])

patch("utils/recorder/round/RoundVideoGlProcessor.java", [
    ('''private RoundVideoShapeRenderer shapeRenderer;''',
     '''boolean supergramLocal;
    private RoundVideoShapeRenderer shapeRenderer;'''),
    ('''private void cutPreviewShape(int width, int height) {''',
     '''private void cutPreviewShape(int width, int height) {
        cutShape(width, height, false);
    }

    private void cutShape(int width, int height, boolean encoding) {'''),
    ('''if (previewShapeByView && !turnCut) return;''',
     '''if (!encoding && previewShapeByView && !turnCut) return;'''),
    ('''if (presentationTime < presentationTimeLimitNs) {
                submitFrame(presentationTime);
            }
            renderPreviewAndNotify(cameraTexture, matrix);''',
     '''if (presentationTime < presentationTimeLimitNs) {
                if (supergramLocal && pipOn) {
                    drawDualPip(cameraTexture, matrix, outputWidth, outputHeight, false);
                    cutShape(outputWidth, outputHeight, true);
                    drawDualPip(cameraTexture, matrix, outputWidth, outputHeight, true);
                    submitFrame(presentationTime, true);
                } else {
                    submitFrame(presentationTime);
                }
            }
            renderPreviewAndNotify(cameraTexture, matrix);'''),
    ('''private void submitFrame(long presentationTime) {''',
     '''private void submitFrame(long presentationTime) {
        submitFrame(presentationTime, false);
    }

    private void submitFrame(long presentationTime, boolean composed) {
        // Include switch frames. The encoder and uploader see only the final square.
        if (supergramLocal && !composed && shapeRadii != null) {
            cutShape(outputWidth, outputHeight, true);
        }'''),
])

