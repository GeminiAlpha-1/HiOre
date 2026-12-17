package dev.hiore.adapter262;

import dev.hiore.api.FitPolicy;
import dev.hiore.components.platform.ITimeSource;
import dev.hiore.core.geom.Rect2f;

/**
 * Per-frame driver shared by {@link HiOreHost}: updates the scene before resolving this frame’s layout and
 * forwards the platform delta unchanged. {@link FitPolicy#NONE} keeps the original 1:1 centred
 * behaviour; {@link FitPolicy#CONTAIN} uniformly scales the base canvas to fit the viewport while
 * always laying the tree out at its logical size (never shrinking sceneWidth/sceneHeight, which
 * would collapse internal layout).
 */
final class SceneTickDriver {
    private final ITimeSource timeSource;
    private final LayoutSink layoutSink;
    private final UpdateSink updateSink;
    private final FitPolicy fitPolicy;
    private final float minFitScale;
    private final float maxFitScale;
    private final float fitMargin;
    private final Rect2f viewport = new Rect2f();
    private float offsetX;
    private float offsetY;
    private float scale = 1f;

    SceneTickDriver(ITimeSource timeSource, LayoutSink layoutSink, UpdateSink updateSink) {
        this(timeSource, layoutSink, updateSink, FitPolicy.NONE, 0.25f, 1f, 8f);
    }

    SceneTickDriver(ITimeSource timeSource, LayoutSink layoutSink, UpdateSink updateSink,
                    FitPolicy fitPolicy, float minFitScale, float maxFitScale, float fitMargin) {
        if (timeSource == null || layoutSink == null || updateSink == null) {
            throw new NullPointerException("scene tick dependency");
        }
        this.timeSource = timeSource;
        this.layoutSink = layoutSink;
        this.updateSink = updateSink;
        this.fitPolicy = fitPolicy == null ? FitPolicy.NONE : fitPolicy;
        this.minFitScale = minFitScale;
        this.maxFitScale = maxFitScale;
        this.fitMargin = fitMargin;
    }

    void tick(float viewportWidth, float viewportHeight, float sceneWidth, float sceneHeight) {
        updateSink.update(timeSource.deltaSeconds());
        layout(viewportWidth, viewportHeight, sceneWidth, sceneHeight);
    }

    void layout(float viewportWidth, float viewportHeight, float sceneWidth, float sceneHeight) {
        if (fitPolicy == FitPolicy.CONTAIN) {
            float availW = Math.max(1f, viewportWidth - fitMargin * 2f);
            float availH = Math.max(1f, viewportHeight - fitMargin * 2f);
            float safeSceneW = Math.max(1f, sceneWidth);
            float safeSceneH = Math.max(1f, sceneHeight);
            float rawScale = Math.min(availW / safeSceneW, availH / safeSceneH);
            scale = Math.max(minFitScale, Math.min(maxFitScale, rawScale));
            offsetX = (viewportWidth - sceneWidth * scale) * 0.5f;
            offsetY = (viewportHeight - sceneHeight * scale) * 0.5f;
            // Lay the tree out at its logical size; the fit transform is applied only at render time.
            viewport.set(0f, 0f, sceneWidth, sceneHeight);
        } else {
            scale = 1f;
            offsetX = (viewportWidth - sceneWidth) * 0.5f;
            offsetY = (viewportHeight - sceneHeight) * 0.5f;
            viewport.set(offsetX, offsetY, sceneWidth, sceneHeight);
        }
        layoutSink.layout(viewport);
    }

    Rect2f viewport() {
        return viewport;
    }

    float offsetX() {
        return offsetX;
    }

    float offsetY() {
        return offsetY;
    }

    float scale() {
        return scale;
    }

    FitTransform transform() {
        return new FitTransform(offsetX, offsetY, scale);
    }

    record FitTransform(float offsetX, float offsetY, float scale) {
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