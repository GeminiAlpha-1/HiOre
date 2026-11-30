package dev.hiore.adapter262;

import dev.hiore.components.platform.IModelPreviewHandle;
import dev.hiore.core.geom.Rect2f;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Fabric26ModelPreviewTest {
    private static final Rect2f RECT = new Rect2f(4f, 5f, 160f, 160f);
    private static final float PARTIAL_TICK = 0.25f;

    @Test
    void dispatchForwardsEveryPreviewParameter() {
        RecordingRenderer target = new RecordingRenderer();
        Handle handle = new Handle(true);

        Fabric26GameObjectRenderer.dispatch(target, null, handle, RECT, 12f, 34f, 1.5f, true,
                PARTIAL_TICK);

        assertEquals(1, target.calls);
        assertSame(handle, target.handle);
        assertSame(RECT, target.rect);
        assertEquals(12f, target.yaw);
        assertEquals(34f, target.pitch);
        assertEquals(1.5f, target.zoom);
        assertTrue(target.orthographic);
        assertEquals(PARTIAL_TICK, target.partialTick);
    }

    @Test
    void rendererFailureIsIsolatedFromTheFrame() {
        RecordingRenderer target = new RecordingRenderer();
        target.fail = true;

        assertDoesNotThrow(() -> Fabric26GameObjectRenderer.dispatch(target, null,
                new Handle(true), RECT, 0f, 0f, 1f, false, PARTIAL_TICK));
        assertEquals(1, target.calls);
    }

    @Test
    void unboundRendererOrMissingHandleIsANoOp() {
        Fabric26GameObjectRenderer renderer = new Fabric26GameObjectRenderer();
        assertDoesNotThrow(() -> renderer.submitModel(new Handle(true), RECT, 0f, 0f, 1f, false));

        RecordingRenderer target = new RecordingRenderer();
        renderer.setModelPreviewRenderer(target);
        assertDoesNotThrow(() -> renderer.submitModel(null, RECT, 0f, 0f, 1f, false));
        assertEquals(0, target.calls);
    }

    @Test
    void missingExtractorAccessorIsANoOp() {
        assertNull(OreGuiRenderState.state(null));
    }

    private record Handle(boolean ready) implements IModelPreviewHandle {
        @Override
        public String key() {
            return "test-model";
        }

        @Override
        public boolean isReady() {
            return ready;
        }
    }

    private static final class RecordingRenderer implements IModelPreviewRenderer {
        private int calls;
        private IModelPreviewHandle handle;
        private Rect2f rect;
        private float yaw;
        private float pitch;
        private float zoom;
        private boolean orthographic;
        private float partialTick;
        private boolean fail;

        @Override
        public void submit(IModelPreviewHandle handle, GuiGraphicsExtractor extractor, Rect2f rect,
                           float yaw, float pitch, float zoom, boolean orthographic,
                           float partialTick) {
            calls++;
            this.handle = handle;
            this.rect = rect;
            this.yaw = yaw;
            this.pitch = pitch;
            this.zoom = zoom;
            this.orthographic = orthographic;
            this.partialTick = partialTick;
            if (fail) {
                throw new IllegalStateException("renderer boom");
            }
        }
    }
}