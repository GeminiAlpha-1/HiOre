package dev.hiore.components;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OreToastTest {
    @Test
    void showDefaultsToDwellAndFadesIn() {
        ComponentContext context = TestFixtures.context();
        OreToast toast = new OreToast(context, TestFixtures.text("saved"), ToastSeverity.SUCCESS);
        toast.show();
        assertEquals(3.5f, toast.remaining(), 0.001f);
        toast.layoutNode().frame().set(0f, 0f, 240f, 36f);
        toast.syncFrames();

        TestRenderContext ctx = new TestRenderContext();
        toast.renderBackground(ctx);
        assertEquals(0, ctx.rectCount());
        toast.update(0.2f);
        toast.renderBackground(ctx);
        assertTrue(ctx.rectCount() > 0);
    }

    @Test
    void overlayRemovesExpiredToast() {
        ComponentContext context = TestFixtures.context();
        OverlayManager manager = new OverlayManager();
        OreToast toast = new OreToast(context, TestFixtures.text("saved"), ToastSeverity.SUCCESS);
        toast.show();
        manager.push(toast, OverlayManager.Layer.TOAST);

        manager.update(4f);

        assertTrue(manager.overlays().isEmpty());
    }
}