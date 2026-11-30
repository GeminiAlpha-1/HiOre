package dev.oreui.adapter262;

import dev.oreui.components.platform.ITimeSource;
import dev.oreui.core.geom.Rect2f;

/**
 * Per-frame driver shared by {@link OreUiHost}: re-centres the scene inside the current OreUI
 * viewport, lays it out and forwards the platform delta unchanged. Keeping the delta source
 * outside the host makes animation timing independent from the hard-coded 20 TPS step.
 */
final class SceneTickDriver {
    private final ITimeSource timeSource;
    private final LayoutSink layoutSink;
    private final UpdateSink updateSink;
    private final Rect2f viewport = new Rect2f();

    SceneTickDriver(ITimeSource timeSource, LayoutSink layoutSink, UpdateSink updateSink) {
        if (timeSource == null || layoutSink == null || updateSink == null) {
            throw new NullPointerException("scene tick dependency");
        }
        this.timeSource = timeSource;
        this.layoutSink = layoutSink;
        this.updateSink = updateSink;
    }

    void tick(float viewportWidth, float viewportHeight, float sceneWidth, float sceneHeight) {
        float x = (viewportWidth - sceneWidth) * 0.5f;
        float y = (viewportHeight - sceneHeight) * 0.5f;
        viewport.set(x, y, sceneWidth, sceneHeight);
        layoutSink.layout(viewport);
        updateSink.update(timeSource.deltaSeconds());
    }

    Rect2f viewport() {
        return viewport;
    }

    @FunctionalInterface
    interface LayoutSink {
        void layout(Rect2f viewport);
    }

    @FunctionalInterface
    interface UpdateSink {
        void update(float deltaSeconds);
    }
}