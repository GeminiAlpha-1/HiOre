package dev.hiore.components;

import dev.hiore.components.platform.IInputEvent;
import dev.hiore.components.platform.InputEvent;
import dev.hiore.core.geom.Rect2f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * E6: an open OreModSwitcherDrawer exclusive-intercepts all input (no passthrough to the underlying
 * tree) and is removed from the overlay entries once the backdrop closes it.
 */
class OreModSwitcherDrawerExclusiveTest {
    private static final Rect2f VIEWPORT = new Rect2f(0f, 0f, 400f, 300f);

    private static final class RecordingRoot extends OreWidget {
        private int moves;
        private int downs;

        private RecordingRoot(ComponentContext context) {
            super(context);
            style().width(VIEWPORT.width()).height(VIEWPORT.height());
        }

        @Override
        public boolean pointerMove(float x, float y) {
            moves++;
            return true;
        }

        @Override
        public boolean pointerDown(float x, float y) {
            downs++;
            return true;
        }
    }

    private static InputEvent pointer(IInputEvent.Kind kind, float x, float y) {
        return new InputEvent(kind, x, y, 0, 0, '\0');
    }

    @Test
    void drawerInterceptsAllEventsAndBackdropRemovesIt() {
        ComponentContext ctx = TestFixtures.context();
        RecordingRoot root = new RecordingRoot(ctx);
        ComponentTree tree = new ComponentTree(root);
        tree.layout(VIEWPORT);

        OreModSwitcherDrawer drawer = new OreModSwitcherDrawer(ctx,
                List.of(new OreModSwitcherDrawer.Item("mod:a", new LiteralText("Alpha"),
                        OreIcons.DOT, null, false)),
                id -> {
                }, () -> {
                });
        tree.overlayManager().push(drawer, OverlayManager.Layer.MODAL);
        tree.layout(VIEWPORT);
        drawer.setOpen(true);

        // Right-side backdrop area (x > 160): all these must be consumed by the drawer, not the tree.
        assertTrue(tree.dispatch(pointer(IInputEvent.Kind.POINTER_MOVE, 300f, 100f)));
        assertTrue(tree.dispatch(pointer(IInputEvent.Kind.WHEEL, 300f, 100f)));
        assertTrue(tree.dispatch(new InputEvent(IInputEvent.Kind.KEY_DOWN, 0f, 0f,
                KeyCodes.ENTER, 0, '\0')));
        assertEquals(0, root.moves, "POINTER_MOVE must not reach the underlying tree");
        assertEquals(0, root.downs, "POINTER_DOWN must not reach the underlying tree");
        assertTrue(drawer.isOpen(), "hovering/keys must not close the drawer");

        // Backdrop POINTER_DOWN closes and removes the drawer.
        assertTrue(tree.dispatch(pointer(IInputEvent.Kind.POINTER_DOWN, 300f, 100f)));
        assertFalse(drawer.isOpen());
        assertEquals(0, root.downs, "backdrop click must not leak to the tree");
        for (OreWidget overlay : tree.overlayManager().overlays()) {
            assertFalse(overlay == drawer, "closed drawer must be removed from entries");
        }
    }
}