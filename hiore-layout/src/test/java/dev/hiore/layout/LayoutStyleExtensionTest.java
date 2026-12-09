package dev.hiore.layout;

import dev.hiore.core.geom.Insets;
import dev.hiore.core.geom.Rect2f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * E1: positioning, wrapping, shrink, max-size and margin exposed through {@link LayoutStyle} and
 * mapped onto the vendored Taffy engine.
 */
class LayoutStyleExtensionTest {
    private static LayoutNode box(float width, float height) {
        return new LayoutNode(new LayoutStyle().width(width).height(height));
    }

    private static LayoutNode root(LayoutStyle style, LayoutNode... children) {
        LayoutNode root = new LayoutNode(style);
        for (LayoutNode child : children) {
            root.addChild(child);
        }
        return root;
    }

    private static void compute(LayoutNode root, float width, float height) {
        LayoutEngine engine = new LayoutEngine();
        engine.setRoot(root);
        engine.compute(new Rect2f(0f, 0f, width, height));
    }

    @Test
    void defaultsAreRelativeAndNoWrap() {
        LayoutStyle style = new LayoutStyle();
        assertEquals(LayoutStyle.Position.RELATIVE, style.position());
        assertEquals(LayoutStyle.Wrap.NO_WRAP, style.wrap());
        assertTrue(Float.isNaN(style.insetLeft()));
        assertTrue(Float.isNaN(style.insetTop()));
        assertTrue(Float.isNaN(style.insetRight()));
        assertTrue(Float.isNaN(style.insetBottom()));
        assertTrue(Float.isNaN(style.maxWidth()));
        assertTrue(Float.isNaN(style.maxHeight()));
        assertEquals(1f, style.flexShrink(), 0.0001f);
        assertEquals(0f, style.margin().left(), 0.0001f);
    }

    @Test
    void copyFromCopiesNewFields() {
        LayoutStyle style = new LayoutStyle()
                .position(LayoutStyle.Position.ABSOLUTE)
                .wrap(LayoutStyle.Wrap.WRAP)
                .left(1f).top(2f).right(3f).bottom(4f)
                .maxWidth(200f).maxHeight(150f)
                .flexShrink(0.5f)
                .margin(new Insets(5f, 6f, 7f, 8f));
        LayoutStyle copy = new LayoutStyle().copyFrom(style);
        assertEquals(LayoutStyle.Position.ABSOLUTE, copy.position());
        assertEquals(LayoutStyle.Wrap.WRAP, copy.wrap());
        assertEquals(1f, copy.insetLeft(), 0.0001f);
        assertEquals(2f, copy.insetTop(), 0.0001f);
        assertEquals(3f, copy.insetRight(), 0.0001f);
        assertEquals(4f, copy.insetBottom(), 0.0001f);
        assertEquals(200f, copy.maxWidth(), 0.0001f);
        assertEquals(150f, copy.maxHeight(), 0.0001f);
        assertEquals(0.5f, copy.flexShrink(), 0.0001f);
        assertEquals(8f, copy.margin().left(), 0.0001f);
    }

    @Test
    void flexShrinkClampsNegativeToZero() {
        assertEquals(0f, new LayoutStyle().flexShrink(-3f).flexShrink(), 0.0001f);
    }

    @Test
    void absolutePositionIsExactAndOutOfFlow() {
        LayoutNode flow = box(50f, 20f);
        LayoutNode absolute = new LayoutNode(new LayoutStyle()
                .width(30f).height(10f)
                .position(LayoutStyle.Position.ABSOLUTE)
                .left(120f).top(40f));
        compute(root(new LayoutStyle().alignItems(LayoutStyle.Align.START), flow, absolute),
                200f, 100f);
        assertEquals(120f, absolute.frame().x(), 0.5f);
        assertEquals(40f, absolute.frame().y(), 0.5f);
        // The absolute node is out of flow: the streaming sibling keeps the leading position.
        assertEquals(0f, flow.frame().x(), 0.5f);
    }

    @Test
    void wrapBreaksToNextLine() {
        LayoutNode a = box(40f, 20f);
        LayoutNode b = box(40f, 20f);
        LayoutNode c = box(40f, 20f);
        compute(root(new LayoutStyle()
                .alignItems(LayoutStyle.Align.START)
                .wrap(LayoutStyle.Wrap.WRAP), a, b, c), 100f, 100f);
        assertEquals(0f, a.frame().y(), 0.5f);
        assertEquals(0f, b.frame().y(), 0.5f);
        assertTrue(c.frame().y() >= 20f - 0.5f, "third child must wrap to the next line: " + c.frame().y());
    }

    @Test
    void flexShrinkZeroPreventsCollapse() {
        LayoutNode a = new LayoutNode(new LayoutStyle().width(80f).height(20f).flexShrink(0f));
        LayoutNode b = new LayoutNode(new LayoutStyle().width(80f).height(20f).flexShrink(0f));
        compute(root(new LayoutStyle().alignItems(LayoutStyle.Align.START), a, b), 100f, 100f);
        assertTrue(a.frame().width() >= 79.5f, "flexShrink(0) must not collapse: " + a.frame().width());
        assertTrue(b.frame().width() >= 79.5f, "flexShrink(0) must not collapse: " + b.frame().width());
    }

    @Test
    void maxWidthClampsChild() {
        LayoutNode child = new LayoutNode(new LayoutStyle().width(120f).height(20f).maxWidth(50f));
        compute(root(new LayoutStyle().alignItems(LayoutStyle.Align.START), child), 200f, 100f);
        assertEquals(50f, child.frame().width(), 0.5f);
    }

    @Test
    void marginOffsetsChild() {
        LayoutNode child = new LayoutNode(new LayoutStyle().width(40f).height(20f)
                .margin(new Insets(5f, 5f, 5f, 5f)));
        compute(root(new LayoutStyle().alignItems(LayoutStyle.Align.START), child), 200f, 100f);
        assertEquals(5f, child.frame().x(), 0.5f);
        assertEquals(5f, child.frame().y(), 0.5f);
    }
}