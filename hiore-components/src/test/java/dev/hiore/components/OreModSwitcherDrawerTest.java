package dev.hiore.components;

import dev.hiore.components.platform.IRenderContext;
import dev.hiore.components.platform.IText;
import dev.hiore.components.platform.InputEvent;
import dev.hiore.components.platform.IInputEvent;
import dev.hiore.core.geom.Rect2f;
import dev.hiore.theme.ColorRole;
import dev.hiore.theme.OreTokens;
import dev.hiore.theme.TypeRole;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** E6: OreModSwitcherDrawer selection, current highlight, backdrop/ESC close. */
class OreModSwitcherDrawerTest {
    private static final Rect2f VIEWPORT = new Rect2f(0f, 0f, 400f, 300f);

    private static List<OreModSwitcherDrawer.Item> items() {
        return List.of(
                new OreModSwitcherDrawer.Item("mod:a", new LiteralText("Alpha"), OreIcons.DOT, null, false),
                new OreModSwitcherDrawer.Item("mod:b", new LiteralText("Beta"), OreIcons.DOT, null, true));
    }

    @Test
    void selectingRowReportsIdAndCloses() {
        AtomicReference<String> selected = new AtomicReference<>();
        OreModSwitcherDrawer drawer = new OreModSwitcherDrawer(TestFixtures.context(), items(),
                selected::set, () -> {
                });
        OverlayManager overlays = new OverlayManager();
        overlays.push(drawer, OverlayManager.Layer.MODAL);
        overlays.layout(VIEWPORT);
        drawer.setOpen(true);

        // Row 0 (Alpha) top = 20, centre y = 32; drawer x in [0,160].
        overlays.dispatch(new InputEvent(IInputEvent.Kind.POINTER_DOWN, 80f, 32f, 0, 0, '\0'));

        assertEquals("mod:a", selected.get());
        assertFalse(drawer.isOpen());
    }

    @Test
    void backdropClickClosesDrawer() {
        OreModSwitcherDrawer drawer = new OreModSwitcherDrawer(TestFixtures.context(), items(),
                id -> {
                }, () -> {
                });
        OverlayManager overlays = new OverlayManager();
        overlays.push(drawer, OverlayManager.Layer.MODAL);
        overlays.layout(VIEWPORT);
        drawer.setOpen(true);

        overlays.dispatch(new InputEvent(IInputEvent.Kind.POINTER_DOWN, 300f, 100f, 0, 0, '\0'));

        assertFalse(drawer.isOpen(), "clicking the backdrop to the right must close the drawer");
    }

    @Test
    void closeTopClosesDrawer() {
        OreModSwitcherDrawer drawer = new OreModSwitcherDrawer(TestFixtures.context(), items(),
                id -> {
                }, () -> {
                });
        OverlayManager overlays = new OverlayManager();
        overlays.push(drawer, OverlayManager.Layer.MODAL);
        overlays.layout(VIEWPORT);
        drawer.setOpen(true);

        assertTrue(overlays.closeTop());
        assertFalse(drawer.isOpen());
        assertNull(overlays.topModal());
    }

    @Test
    void currentItemRendersAccentBar() {
        OreModSwitcherDrawer drawer = new OreModSwitcherDrawer(TestFixtures.context(), items(),
                id -> {
                }, () -> {
                });
        OverlayManager overlays = new OverlayManager();
        overlays.push(drawer, OverlayManager.Layer.MODAL);
        overlays.layout(VIEWPORT);
        drawer.setOpen(true);

        RecordingContext ctx = new RecordingContext();
        drawer.renderBackground(ctx);
        int accent = OreTokens.DARK.color(ColorRole.ACCENT_DEFAULT);
        assertTrue(ctx.argbs.contains(accent), "current item must draw an ACCENT highlight bar");
    }

    private static final class RecordingContext implements IRenderContext {
        private final List<Integer> argbs = new java.util.ArrayList<>();

        @Override
        public void begin() {
        }

        @Override
        public void end() {
        }

        @Override
        public void submitPixelRect(Rect2f rect, int argb) {
            argbs.add(argb);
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

        @Override
        public void submitTexture(String textureId, Rect2f rect, int tintArgb) {
        }
    }
}