package dev.hiore.adapter262;

/**
 * Decides when a screen host should synthesize a passive {@code POINTER_MOVE} so hover state
 * follows the mouse even when no button is held (issue 19). Drag moves are already forwarded by
 * {@link Fabric26InputBridge}; this tracker only fires for the first frame, actual movement, and a
 * one-shot refresh after a release (which can leave hover parked on a widget that was dragged away
 * from).
 */
final class PassivePointerTracker {
    private float lastX;
    private float lastY;
    private boolean known;

    boolean shouldDispatch(float x, float y, boolean pointerDown, boolean refresh) {
        boolean moved = !known || x != lastX || y != lastY;
        known = true;
        lastX = x;
        lastY = y;
        return !pointerDown && (moved || refresh);
    }

    void reset() {
        known = false;
    }
}