package dev.hiore.components;

import dev.hiore.components.platform.IRenderContext;
import dev.hiore.components.platform.IText;
import dev.hiore.core.geom.Rect2f;
import dev.hiore.theme.ColorRole;
import dev.hiore.theme.TypeRole;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** E1: {@link OreBox} is a paint-free layout container that can optionally clip children. */
class OreBoxTest {
    private static final Rect2f VIEWPORT = new Rect2f(0f, 0f, 300f, 200f);

    private static OreBox laidOut(OreBox box) {
        ComponentTree tree = new ComponentTree(box);
        tree.layout(VIEWPORT);
        tree.layout(VIEWPORT);
        return box;
    }

    @Test
    void boxPaintsNothing() {
        OreBox box = laidOut(new OreBox(TestFixtures.context()));
        box.style().width(100f).height(50f);

        TestRenderContext ctx = new TestRenderContext();
        box.renderBackground(ctx);
        box.renderForeground(ctx);

        assertEquals(0, ctx.rectCount(), "OreBox itself must submit no pixels");
    }

    @Test
    void clipChildrenPushesAndPopsInPairs() {
        OreBox box = new OreBox(TestFixtures.context()).clipChildren(true);
        box.style().width(100f).height(50f);
        laidOut(box);

        RecordingContext ctx = new RecordingContext();
        box.renderBackground(ctx);
        box.renderForeground(ctx);

        assertEquals(2, ctx.pushes, "one clip per render pass");
        assertEquals(ctx.pushes, ctx.pops, "every pushClip must be paired with a popClip");
        assertTrue(box.clipsChildren());
    }

    private static final class RecordingContext implements IRenderContext {
        private int pushes;
        private int pops;

        @Override
        public void begin() {
        }

        @Override
        public void end() {
        }

        @Override
        public void submitPixelRect(Rect2f rect, int argb) {
        }

        @Override
        public void submitSdfRect(Rect2f rect, int argb, float radius, float border) {
        }

        @Override
        public void submitText(IText text, float x, float y, TypeRole role, ColorRole color) {
        }

        @Override
        public void pushClip(Rect2f rect) {
            pushes++;
        }

        @Override
        public void popClip() {
            pops++;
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