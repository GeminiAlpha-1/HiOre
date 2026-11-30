package dev.hiore.components;

import dev.hiore.components.platform.IGameObjectRenderer;
import dev.hiore.components.platform.IModelPreviewHandle;
import dev.hiore.components.scene.SceneBuilder;
import dev.hiore.components.scene.SceneInstance;
import dev.hiore.core.geom.Rect2f;
import dev.hiore.theme.SizeToken;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OreModelPreviewTest {
    private static final float FRAME_X = 10f;
    private static final float FRAME_Y = 20f;
    private static final float FRAME_SIZE = 160f;
    private static final float EPSILON = 1e-4f;

    @Test
    void defaultsUseModelPreviewTokenAndFreeOrbit() {
        OreModelPreview preview = new OreModelPreview(TestFixtures.context());

        assertEquals(SizeToken.MODEL_PREVIEW.value(), preview.style().width(), EPSILON);
        assertEquals(SizeToken.MODEL_PREVIEW.value(), preview.style().height(), EPSILON);
        assertEquals(ModelPreviewMode.FREE_ORBIT, preview.mode());
        assertTrue(preview.isInteractive());
        assertFalse(preview.isAutoRotate());
        assertFalse(preview.isOrthographic());
        assertTrue(preview.isChromeVisible());
        assertFalse(preview.isReady());
    }

    @Test
    void placeholderIsDrawnUntilTheModelIsReady() {
        FakeRenderer renderer = new FakeRenderer();
        OreModelPreview preview = preview(renderer);
        TestRenderContext ctx = new TestRenderContext();

        preview.renderBackground(ctx);
        assertEquals(0, renderer.calls);
        assertTrue(ctx.rectCount() > 0);

        preview.setModel(new Handle(false));
        preview.renderBackground(ctx);
        assertEquals(0, renderer.calls);

        preview.setModel(new Handle(true));
        assertTrue(preview.isReady());
        preview.renderBackground(ctx);
        assertEquals(1, renderer.calls);
        assertEquals(0f, renderer.yaw, EPSILON);
        assertEquals(15f, renderer.pitch, EPSILON);
        assertEquals(1f, renderer.zoom, EPSILON);
        assertFalse(renderer.orthographic);
    }

    @Test
    void freeOrbitDragsYawAndPitchWithPitchClamp() {
        FakeRenderer renderer = new FakeRenderer();
        OreModelPreview preview = preview(renderer);
        preview.setView(0f, 0f);

        assertTrue(preview.pointerDown(FRAME_X + 10f, FRAME_Y + 10f));
        assertTrue(preview.isDragging());
        assertTrue(preview.pointerMove(FRAME_X + 20f, FRAME_Y + 10f));
        preview.update(1f / 60f);
        assertEquals(0.75f, preview.yaw(), EPSILON);

        assertTrue(preview.pointerMove(FRAME_X + 20f, FRAME_Y - 1000f));
        preview.update(10f);
        assertEquals(89f, preview.pitch(), EPSILON);
        assertTrue(preview.pointerUp(FRAME_X + 20f, FRAME_Y - 1000f));
        assertFalse(preview.isDragging());
    }

    @Test
    void wheelZoomClampsAndFreeOrbitConsumesIt() {
        OreModelPreview preview = preview(new FakeRenderer());
        preview.setZoom(0.5f);

        assertTrue(preview.wheel(-1));
        assertEquals(0.5f, preview.zoom(), EPSILON);
        assertTrue(preview.wheel(100));
        assertEquals(2f, preview.zoom(), EPSILON);
    }

    @Test
    void autoOrbitRotatesConstantlyAndIgnoresPointerInput() {
        OreModelPreview preview = preview(new FakeRenderer());
        preview.setMode(ModelPreviewMode.AUTO_ORBIT);
        preview.setView(100f, 40f);

        assertTrue(preview.isAutoRotate());
        assertFalse(preview.isInteractive());
        preview.update(1f);
        assertEquals(130f, preview.yaw(), EPSILON);
        assertEquals(40f, preview.pitch(), EPSILON);

        assertFalse(preview.pointerDown(FRAME_X + 10f, FRAME_Y + 10f));
        assertFalse(preview.pointerMove(FRAME_X + 20f, FRAME_Y + 20f));
        assertFalse(preview.pointerUp(FRAME_X + 20f, FRAME_Y + 20f));
        assertFalse(preview.wheel(1));
    }

    @Test
    void fixedModeFreezesViewAndSupportsOrthographicProjection() {
        FakeRenderer renderer = new FakeRenderer();
        OreModelPreview preview = preview(renderer);
        preview.setMode(ModelPreviewMode.FIXED);
        preview.setView(45f, 30f);
        preview.setZoom(1.5f);
        preview.setOrthographic(true);
        preview.setModel(new Handle(true));

        assertFalse(preview.isInteractive());
        assertFalse(preview.isAutoRotate());
        assertTrue(preview.isOrthographic());
        preview.update(1f);
        assertEquals(45f, preview.yaw(), EPSILON);
        assertEquals(30f, preview.pitch(), EPSILON);

        assertFalse(preview.pointerDown(FRAME_X + 10f, FRAME_Y + 10f));
        assertFalse(preview.wheel(1));
        preview.renderBackground(new TestRenderContext());
        assertEquals(1, renderer.calls);
        assertTrue(renderer.orthographic);
        assertEquals(1.5f, renderer.zoom, EPSILON);
    }

    @Test
    void rendererExceptionFallsBackToPlaceholderWithoutQuarantine() {
        FakeRenderer renderer = new FakeRenderer();
        renderer.fail = true;
        OreModelPreview preview = preview(renderer);
        preview.setModel(new Handle(true));

        assertDoesNotThrow(() -> preview.renderBackground(new TestRenderContext()));
        assertFalse(preview.isQuarantined());
    }

    @Test
    void chromeHiddenSkipsBackgroundAndSubmitsFullBounds() {
        FakeRenderer renderer = new FakeRenderer();
        OreModelPreview preview = preview(renderer);
        preview.setChromeVisible(false);
        preview.setModel(new Handle(true));
        TestRenderContext ctx = new TestRenderContext();

        preview.renderBackground(ctx);

        assertEquals(0, ctx.rectCount());
        assertEquals(1, renderer.calls);
        assertEquals(FRAME_X, renderer.modelX, EPSILON);
        assertEquals(FRAME_Y, renderer.modelY, EPSILON);
        assertEquals(FRAME_SIZE, renderer.modelW, EPSILON);
        assertEquals(FRAME_SIZE, renderer.modelH, EPSILON);
    }

    @Test
    void chromeVisibleInsetsModelRectAndKeepsBackground() {
        FakeRenderer renderer = new FakeRenderer();
        OreModelPreview preview = preview(renderer);
        preview.setModel(new Handle(true));
        TestRenderContext ctx = new TestRenderContext();

        preview.renderBackground(ctx);

        assertTrue(ctx.rectCount() > 0);
        assertEquals(1, renderer.calls);
        assertTrue(renderer.modelX > FRAME_X);
        assertTrue(renderer.modelY > FRAME_Y);
    }

    @Test
    void chromeHiddenHidesPlaceholderCrossButKeepsText() {
        OreModelPreview preview = preview(new FakeRenderer());
        preview.setChromeVisible(false);
        preview.setPlaceholderText(TestFixtures.text("missing model"));
        TestRenderContext ctx = new TestRenderContext();

        preview.renderBackground(ctx);
        assertEquals(0, ctx.rectCount());

        preview.renderForeground(ctx);
        assertTrue(ctx.textCount() > 0);
    }

    @Test
    void chromeHiddenDoesNotAffectInput() {
        OreModelPreview preview = preview(new FakeRenderer());
        preview.setChromeVisible(false);

        assertTrue(preview.pointerDown(FRAME_X + 1f, FRAME_Y + 1f));
        assertTrue(preview.pointerUp(FRAME_X + 1f, FRAME_Y + 1f));
        assertTrue(preview.wheel(1));
    }

    @Test
    void clearModelStopsSubmissionAndReadinessPolling() {
        FakeRenderer renderer = new FakeRenderer();
        OreModelPreview preview = preview(renderer);
        preview.setModel(new Handle(true));
        preview.clearModel();
        preview.renderBackground(new TestRenderContext());

        assertEquals(0, renderer.calls);
        assertFalse(preview.isReady());
        assertNull(preview.model());
    }

    @Test
    void sceneBuilderAndRegistryExposeThePreview() {
        Handle handle = new Handle(true);
        SceneInstance instance = SceneBuilder.column()
                .modelPreview(handle)
                .build()
                .instantiate(TestFixtures.context());

        OreWidget first = instance.root().children().get(0);
        assertTrue(first instanceof OreModelPreview);
        assertEquals(handle, ((OreModelPreview) first).model());

        SceneInstance chromeOffInstance = SceneBuilder.column()
                .modelPreview(handle, false)
                .build()
                .instantiate(TestFixtures.context());
        OreModelPreview chromeOff = (OreModelPreview) chromeOffInstance.root().children().get(0);
        assertFalse(chromeOff.isChromeVisible());

        ComponentRegistry registry = new ComponentRegistry()
                .register(OreModelPreview.KEY, OreModelPreview::new);
        assertNotNull(registry.create(OreModelPreview.KEY, TestFixtures.context()));
        assertTrue(registry.contains(OreModelPreview.KEY));
    }

    @Test
    void placeholderTextRendersOnlyWhenNotReady() {
        OreModelPreview preview = preview(new FakeRenderer());
        preview.setPlaceholderText(TestFixtures.text("missing model"));
        TestRenderContext ctx = new TestRenderContext();

        preview.renderForeground(ctx);
        assertTrue(ctx.textCount() > 0);

        preview.setModel(new Handle(true));
        TestRenderContext readyCtx = new TestRenderContext();
        preview.renderForeground(readyCtx);
        assertEquals(0, readyCtx.textCount());
    }

    private static OreModelPreview preview(IGameObjectRenderer renderer) {
        OreModelPreview preview = new OreModelPreview(TestFixtures.context(renderer));
        preview.layoutNode().frame().set(FRAME_X, FRAME_Y, FRAME_SIZE, FRAME_SIZE);
        preview.syncFrames();
        return preview;
    }

    private static final class Handle implements IModelPreviewHandle {
        private final boolean ready;

        private Handle(boolean ready) {
            this.ready = ready;
        }

        @Override
        public String key() {
            return "test-model";
        }

        @Override
        public boolean isReady() {
            return ready;
        }
    }

    private static final class FakeRenderer implements IGameObjectRenderer {
        private int calls;
        private float yaw;
        private float pitch;
        private float zoom;
        private boolean orthographic;
        private float modelX;
        private float modelY;
        private float modelW;
        private float modelH;
        private boolean fail;

        @Override
        public void submitItem(IItemHandle handle, Rect2f rect, float scale) {
        }

        @Override
        public void submitFluid(IFluidHandle handle, Rect2f rect) {
        }

        @Override
        public void submitEntity(IEntityHandle handle, Rect2f rect, float yaw, float pitch) {
        }

        @Override
        public void submitModel(IModelPreviewHandle handle, Rect2f rect, float yaw, float pitch,
                                float zoom, boolean orthographic) {
            calls++;
            this.yaw = yaw;
            this.pitch = pitch;
            this.zoom = zoom;
            this.orthographic = orthographic;
            this.modelX = rect.x();
            this.modelY = rect.y();
            this.modelW = rect.width();
            this.modelH = rect.height();
            if (fail) {
                throw new IllegalStateException("model renderer boom");
            }
        }
    }

}