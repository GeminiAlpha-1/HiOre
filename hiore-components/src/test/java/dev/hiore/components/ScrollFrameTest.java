package dev.hiore.components;

import dev.hiore.api.SceneSize;
import dev.hiore.components.platform.IInputEvent;
import dev.hiore.components.platform.InputEvent;
import dev.hiore.components.scene.SceneBuilder;
import dev.hiore.core.geom.Rect2f;
import dev.hiore.theme.SizeToken;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScrollFrameTest {
    private final Rect2f view = new Rect2f(0, 0, 320, 220);

    @Test
    void expandingDoesNotCompressEarlierRowsForOneFrame() {
        var rows = SceneBuilder.column().label("anchor").accordion("General", "details");
        for (int i = 0; i < 12; i++) {
            rows.label("row");
        }
        var scene = SceneBuilder.create(SceneSize.MEDIUM).scrollPane(ScrollBarPolicy.ALWAYS,
                SizeToken.SCROLL_HEIGHT, rows).build().instantiate(TestFixtures.context());
        var pane = (OreScrollPane) scene.root().children().getFirst();
        var anchor = pane.content().children().getFirst();
        var section = (OreAccordion) pane.content().children().get(1);
        section.setExpanded(0, false);
        scene.layout(view);
        scene.layout(view);
        float height = anchor.bounds().height();
        float previous = pane.content().bounds().height();
        section.toggle(0);
        scene.layout(view);
        float first = pane.content().bounds().height();
        float firstAnchor = anchor.bounds().height();
        scene.layout(view);
        assertTrue(pane.content().bounds().height() > previous);
        assertEquals(pane.content().bounds().height(), first);
        assertEquals(height, firstAnchor);
        pane.scrollBy(first);
        section.toggle(0);
        scene.layout(view);
        assertEquals(previous - pane.bounds().height(), pane.scrollY(), 0.01f);
    }

    @Test
    void clickStaticRowThenPageInBothDirections() {
        var rows = SceneBuilder.column();
        for (int i = 0; i < 12; i++) {
            rows.label("row");
        }
        var scene = SceneBuilder.create(SceneSize.MEDIUM).scrollPane(ScrollBarPolicy.ALWAYS,
                SizeToken.SCROLL_HEIGHT, rows).build().instantiate(TestFixtures.context());
        var tree = scene.tree();
        tree.clearFocus();
        scene.layout(view);
        scene.layout(view);
        var pane = (OreScrollPane) scene.root().children().getFirst();
        var row = pane.content().children().getFirst().bounds();
        tree.dispatch(new InputEvent(IInputEvent.Kind.POINTER_DOWN, row.x()+1, row.y()+1, 0, 0, 0));
        assertSame(pane, tree.focused());
        assertTrue(tree.dispatch(new InputEvent(IInputEvent.Kind.KEY_DOWN, 0, 0, KeyCodes.PAGE_DOWN, 0, 0)));
        assertTrue(pane.scrollY() > 0);
        assertTrue(tree.dispatch(new InputEvent(IInputEvent.Kind.KEY_DOWN, 0, 0, KeyCodes.PAGE_UP, 0, 0)));
        assertEquals(0f, pane.scrollY());
    }
}
