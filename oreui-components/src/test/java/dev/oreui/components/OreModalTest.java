package dev.oreui.components;

import dev.oreui.components.platform.IRenderContext;
import dev.oreui.components.platform.IText;
import dev.oreui.core.geom.Rect2f;
import dev.oreui.theme.ColorRole;
import dev.oreui.theme.OreTokens;
import dev.oreui.theme.TypeRole;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class OreModalTest {
    @Test
    void fullscreenUsesViewportMinusGutter() {
        RecordingContext ctx = render(ModalSize.FULLSCREEN, new Rect2f(0f, 0f, 320f, 240f));

        assertSurface(ctx, 304f, 224f);
    }

    @Test
    void confirmSmallKeepsDesignDimensions() {
        RecordingContext ctx = render(ModalSize.CONFIRM_SM, new Rect2f(0f, 0f, 360f, 240f));

        assertSurface(ctx, 220f, 100f);
    }

    @Test
    void dialogMediumKeepsDesignDimensions() {
        RecordingContext ctx = render(ModalSize.DIALOG_MD, new Rect2f(0f, 0f, 360f, 240f));

        assertSurface(ctx, 320f, 140f);
    }

    private static RecordingContext render(ModalSize size, Rect2f viewport) {
        ComponentContext context = TestFixtures.context();
        OreModal modal = new OreModal(context, TestFixtures.text("Title"), TestFixtures.text("Body"), size);
        modal.setViewport(viewport);
        modal.setOpen(true);
        modal.update(0.2f);
        RecordingContext ctx = new RecordingContext();
        modal.renderBackground(ctx);
        return ctx;
    }

    private static void assertSurface(RecordingContext ctx, float width, float height) {
        int surface = OreTokens.DARK.color(ColorRole.SURFACE_BASE);
        assertTrue(ctx.draws.stream().anyMatch(draw -> draw.argb() == surface
                && draw.rect().width() == width && draw.rect().height() == height),
                () -> "missing panel " + width + "x" + height + " in " + ctx.draws);
    }

    private record Draw(Rect2f rect, int argb) {
    }

    private static final class RecordingContext implements IRenderContext {
        private final List<Draw> draws = new ArrayList<>();

        @Override
        public void begin() {
        }

        @Override
        public void end() {
        }

        @Override
        public void submitPixelRect(Rect2f rect, int argb) {
            draws.add(new Draw(new Rect2f(rect.x(), rect.y(), rect.width(), rect.height()), argb));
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