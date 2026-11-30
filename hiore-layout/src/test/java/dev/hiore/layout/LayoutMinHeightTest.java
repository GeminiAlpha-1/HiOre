package dev.hiore.layout;

import dev.hiore.core.geom.Rect2f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LayoutMinHeightTest {
    @Test
    void childMinHeightPreventsFlexShrink() {
        LayoutNode child = new LayoutNode(new LayoutStyle().width(100f).height(90f).minHeight(90f));
        LayoutNode root = new LayoutNode(new LayoutStyle().direction(LayoutStyle.Direction.COLUMN));
        root.addChild(child);
        LayoutEngine engine = new LayoutEngine();
        engine.setRoot(root);

        engine.compute(new Rect2f(0f, 0f, 100f, 40f));

        assertEquals(40f, root.frame().height(), 0.5f);
        assertEquals(90f, child.frame().height(), 0.5f);
    }
}