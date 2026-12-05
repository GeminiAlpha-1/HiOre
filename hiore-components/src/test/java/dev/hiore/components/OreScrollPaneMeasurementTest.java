package dev.hiore.components;

import dev.hiore.core.geom.Rect2f;
import dev.hiore.layout.LayoutStyle;
import dev.hiore.theme.Space;
import dev.hiore.theme.TypeRole;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * P50 regression: the scroll pane must not measure its content before its own width is known (first
 * layout pass reports width 0), and it must recompute minHeight from the natural height instead of
 * keeping a previously polluted value.
 */
class OreScrollPaneMeasurementTest {

    @Test
    void defersMeasurementUntilWidthIsKnown() {
        ComponentContext context = TestFixtures.context();
        OreSurface content = content(context);
        // No explicit width: both bounds and style width are unknown until a layout pass runs.
        OreScrollPane pane = new OreScrollPane(context, content, ScrollBarPolicy.ALWAYS);

        assertEquals(0f, content.style().minHeight(), 0.001f);
        pane.syncFrames(); // bounds().width()==0 and style width==NaN here
        assertEquals(0f, content.style().minHeight(), 0.001f,
                "content must not be measured at a bogus width before layout computes it");
    }

    @Test
    void recomputesMinHeightFromNaturalHeight() {
        ComponentContext context = TestFixtures.context();
        OreSurface content = content(context);
        OreScrollPane pane = new OreScrollPane(context, content, ScrollBarPolicy.ALWAYS);
        pane.style().width(448f).height(200f);
        // Simulate a value left behind by a premature measurement.
        content.style().minHeight(5000f);

        OreSurface root = new OreSurface(context, SurfaceVariant.PANEL);
        root.style().width(448f).height(320f).direction(LayoutStyle.Direction.COLUMN);
        root.addChild(pane);
        ComponentTree tree = new ComponentTree(root);
        Rect2f viewport = new Rect2f(0f, 0f, 500f, 600f);
        tree.layout(viewport);
        tree.layout(viewport);

        assertTrue(content.style().minHeight() > 0f, "content should be measured once width is stable");
        assertTrue(content.style().minHeight() < 5000f,
                "minHeight must be recomputed from the natural height, not stuck at a polluted value; got "
                        + content.style().minHeight());
        assertEquals(content.style().minHeight(), content.bounds().height(), 0.5f);
    }

    private static OreSurface content(ComponentContext context) {
        OreSurface content = new OreSurface(context, SurfaceVariant.CARD);
        content.style().direction(LayoutStyle.Direction.COLUMN).gap(Space.XXS.value());
        for (int i = 0; i < 6; i++) {
            content.addChild(new OreLabel(context, new LiteralText("line " + i), TypeRole.BODY,
                    LabelOverflow.CLIP, 440));
        }
        return content;
    }
}