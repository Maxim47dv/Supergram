package org.telegram.messenger;

/** Keeps the second camera inside the circle used by standard video note players. */
public final class SupergramRoundFrame {
    private SupergramRoundFrame() {}

    public static float fit(float x, float y, float radius) {
        float dx = x - .5f, dy = y - .5f;
        float limit = Math.max(0f, .49f - radius);
        float distanceSquared = dx * dx + dy * dy;
        return distanceSquared <= limit * limit ? 1f : limit / (float) Math.sqrt(distanceSquared);
    }
}
