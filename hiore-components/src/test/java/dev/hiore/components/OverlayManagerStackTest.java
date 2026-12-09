package dev.hiore.components;

import dev.hiore.components.platform.IInputEvent;
import dev.hiore.components.platform.InputEvent;
import dev.hiore.core.geom.Rect2f;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * E3: dispatch removes a modal that closed itself; closeTop purges stale closed entries and closes
 * the next open modal in one call.
 */
class OverlayManagerStackTest {
    private static final Rect2f VIEWPORT = new Rect2f(0f, 0f, 400f, 300f);

    private static OreModal modal(ComponentContext ctx, float w, float h) {
        OreModal modal = new OreModal(ctx, new LiteralText("T"), new OreBox(ctx), w, h);
        modal.setOnClose(() -> {
        });
        modal.setOpen(true);
        return modal;
    }

    private static InputEvent down(float x, float y) {
        return new InputEvent(IInputEvent.Kind.POINTER_DOWN, x, y, 0, 0, '\0');
    }

    @Test
    void closeTopViaButtonThenCloseTopClosesLowerInOneCall() {
        ComponentContext ctx = TestFixtures.context();
        OreModal lower = modal(ctx, 360f, 260f);
        OreModal top = modal(ctx, 200f, 150f);

        OverlayManager overlays = new OverlayManager();
        overlays.push(lower, OverlayManager.Layer.MODAL);
        overlays.push(top, OverlayManager.Layer.MODAL);
        overlays.layout(VIEWPORT);

        // Top modal (200x150 centred in 400x300): mx=100,my=75; close rect (282,77,16,16).
        assertTrue(overlays.dispatch(down(290f, 85f)), "close-button click must be consumed");
        assertFalse(top.isOpen(), "top modal closes via its close button");
        assertSame(lower, overlays.topModal(), "closed top must be removed, lower becomes top");

        assertTrue(overlays.closeTop(), "closeTop must now close the lower modal");
        assertFalse(lower.isOpen(), "lower modal closed by the same closeTop call");
        assertNull(overlays.topModal());
    }

    @Test
    void closedModalIsPurgedWithoutConsumingClose() {
        ComponentContext ctx = TestFixtures.context();
        OreModal lower = modal(ctx, 300f, 200f);
        OreModal stale = modal(ctx, 200f, 150f);
        OverlayManager overlays = new OverlayManager();
        overlays.push(lower, OverlayManager.Layer.MODAL);
        overlays.push(stale, OverlayManager.Layer.MODAL);
        overlays.layout(VIEWPORT);

        // Close the top directly (simulating external close) to leave a stale closed entry on top.
        stale.setOpen(false);

        assertTrue(overlays.closeTop(), "closeTop should skip stale then close the open lower modal");
        assertFalse(lower.isOpen());
        assertNull(overlays.topModal());
    }
}