package dev.hiore.adapter262;

/**
 * Tracks whether the per-screen Fabric events are bound to the current screen event instances.
 * Fabric rebuilds those instances in {@code Screen.init/resize}, so the host invalidates this
 * binding in {@code BEFORE_INIT} and binds both the tick and remove hooks again in
 * {@code AFTER_INIT}.
 */
final class ScreenHookBinding {
    private boolean bound;

    void bind(Runnable beforeExtract, Runnable remove) {
        if (bound) {
            return;
        }
        bound = true;
        beforeExtract.run();
        remove.run();
    }

    void invalidate() {
        bound = false;
    }

    boolean isBound() {
        return bound;
    }
}