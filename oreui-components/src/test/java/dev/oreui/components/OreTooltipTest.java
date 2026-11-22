package dev.oreui.components;

import dev.oreui.core.geom.Rect2f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OreTooltipTest {
    @Test
    void wrapsLongTextAtDesignMaxWidth() {
        ComponentContext context = TestFixtures.context();
        OreTooltip tooltip = new OreTooltip(context,
                TestFixtures.text("abcdefghijklmnopqrstuvwxyz0123456789ABCDEFGHIJ"),
                TooltipPlacement.BOTTOM);

        assertTrue(tooltip.lines().size() > 1);
        assertTrue(tooltip.style().width() <= 200f);
        assertTrue(tooltip.style().height() > 9f);
    }

    @Test
    void staysHiddenUntilDelayElapsed() {
        ComponentContext context = TestFixtures.context();
        OreTooltip tooltip = new OreTooltip(context, TestFixtures.text("tip"), TooltipPlacement.BOTTOM);
        tooltip.layoutNode().frame().set(0f, 0f, 180f, 26f);
        tooltip.syncFrames();
        TestRenderContext ctx = new TestRenderContext();

        tooltip.renderBackground(ctx);
        assertEquals(0, ctx.rectCount());
        tooltip.update(0.35f);
        tooltip.renderBackground(ctx);
        assertEquals(0, ctx.rectCount());
        tooltip.update(0.1f);
        tooltip.renderBackground(ctx);
        assertTrue(ctx.rectCount() > 0);
    }

    @Test
    void fadesOutFastAfterHide() {
        ComponentContext context = TestFixtures.context();
        OreTooltip tooltip = new OreTooltip(context, TestFixtures.text("tip"), TooltipPlacement.BOTTOM);
        tooltip.update(0.5f);

        tooltip.setShown(false);
        tooltip.update(0.09f);

        TestRenderContext ctx = new TestRenderContext();
        tooltip.renderBackground(ctx);
        assertEquals(0, ctx.rectCount());
    }

    @Test
    void placementClampsInsideViewport() {
        ComponentContext context = TestFixtures.context();
        OreTooltip tooltip = new OreTooltip(context, TestFixtures.text("tip"), TooltipPlacement.BOTTOM);
        tooltip.layoutNode().frame().set(0f, 0f, 180f, 26f);
        tooltip.syncFrames();
        Rect2f viewport = new Rect2f(0f, 0f, 200f, 200f);

        tooltip.place(new Rect2f(190f, 190f, 20f, 10f), viewport);

        assertTrue(tooltip.popup().right() <= 200f);
        assertTrue(tooltip.popup().bottom() <= 200f);
    }
}