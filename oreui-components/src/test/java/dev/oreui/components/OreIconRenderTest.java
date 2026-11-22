package dev.oreui.components;

import dev.oreui.components.platform.IRenderContext;
import dev.oreui.components.platform.IText;
import dev.oreui.core.geom.Rect2f;
import dev.oreui.theme.ColorRole;
import dev.oreui.theme.TypeRole;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OreIconRenderTest {
    @Test
    void upscalesEightGridAsHorizontalRuns() {
        IconKey key = IconKey.of("test:render-icon8");
        IconRegistry.register(key, IconSpec.of(
                0b10000001, 0, 0, 0, 0, 0, 0, 0b10000001));

        RecordingContext ctx = new RecordingContext();
        icon(key, 16).renderBackground(ctx);

        assertEquals(4, ctx.rects);
    }

    @Test
    void downsamplesSixteenGridToEight() {
        int[] rows = new int[16];
        Arrays.fill(rows, 0xFFFF);
        IconKey key = IconKey.of("test:render-icon16");
        IconRegistry.register(key, IconSpec.ofGrid(16, rows));

        RecordingContext ctx = new RecordingContext();
        icon(key, 8).renderBackground(ctx);

        assertEquals(64, ctx.rects);
    }

    @Test
    void thirtyTwoGridSubmitsOneRunPerRow() {
        int[] rows = new int[32];
        Arrays.fill(rows, -1);
        IconKey key = IconKey.of("test:render-icon32");
        IconRegistry.register(key, IconSpec.ofGrid(32, rows));
        assertEquals(32, IconRegistry.require(key).runCount());

        RecordingContext ctx = new RecordingContext();
        icon(key, 32).renderBackground(ctx);

        assertEquals(32, ctx.rects);
    }

    private static OreIcon icon(IconKey key, int size) {
        OreIcon icon = new OreIcon(TestFixtures.context(), key, size);
        icon.layoutNode().frame().set(0f, 0f, size, size);
        icon.syncFrames();
        return icon;
    }

    private static final class RecordingContext implements IRenderContext {
        private int rects;

        @Override
        public void begin() {
        }

        @Override
        public void end() {
        }

        @Override
        public void submitPixelRect(Rect2f rect, int argb) {
            rects++;
        }

        @Override
        public void submitSdfRect(Rect2f rect, int argb, float radius, float border) {
        }

        @Override
        public void submitText(IText text, float x, float y, TypeRole role, ColorRole color) {
        }

        @Override
        public void pushClip(Rect2f rect) {
        }

        @Override
        public void popClip() {
        }

        @Override
        public void pushTransform(float translateX, float translateY, float scale) {
        }

        @Override
        public void popTransform() {
        }

        @Override
        public void pushOpacity(float alpha) {
        }

        @Override
        public void popOpacity() {
        }
    }
}