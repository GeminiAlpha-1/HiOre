package dev.hiore.components;

import dev.hiore.core.geom.Rect2f;
import dev.hiore.theme.SizeToken;
import dev.hiore.theme.TypeRole;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScrollbarDragTest {

    @Test
    void scrollPaneThumbCanBeDragged() {
        ComponentContext context = TestFixtures.context();
        OreSurface content = new OreSurface(context, SurfaceVariant.CARD);
        content.style().width(200f).height(200f);
        OreScrollPane pane = new OreScrollPane(context, content, ScrollBarPolicy.ALWAYS);
        pane.style().width(200f).height(60f);

        ComponentTree tree = new ComponentTree(pane);
        tree.layout(new Rect2f(0f, 0f, 200f, 60f));

        float trackX = pane.bounds().right() - SizeToken.SCROLLBAR_W.value() * 0.5f;
        float y0 = pane.bounds().y() + 3f;

        assertSame(pane, pane.hitTest(trackX, y0), "scrollbar column must hit the scroll pane");
        assertTrue(pane.pointerDown(trackX, y0));
        assertTrue(pane.pointerMove(trackX, pane.bounds().y() + 30f));
        assertTrue(pane.scrollY() > 0f, "dragging the thumb down must scroll the content");
        assertTrue(pane.pointerUp(trackX, pane.bounds().y() + 30f));
        assertTrue(pane.scrollY() > 0f);
    }

    @Test
    void virtualListThumbCanBeDragged() {
        ComponentContext context = TestFixtures.context();
        List<String> items = List.of("a", "b", "c", "d", "e", "f", "g", "h",
                "i", "j", "k", "l", "m", "n", "o", "p");
        OreVirtualList<String> list = new OreVirtualList<>(context, RowHeightPolicy.FIXED, 13f, items,
                (rowContext, value) -> new OreLabel(rowContext, new LiteralText(value),
                        TypeRole.CAPTION, LabelOverflow.CLIP, 150));
        list.style().width(200f).height(52f);

        ComponentTree tree = new ComponentTree(list);
        tree.layout(new Rect2f(0f, 0f, 200f, 52f));

        float trackX = list.bounds().right() - SizeToken.SCROLLBAR_W.value() * 0.5f;
        float y0 = list.bounds().y() + 3f;

        assertSame(list, list.hitTest(trackX, y0), "scrollbar column must hit the list");
        assertTrue(list.pointerDown(trackX, y0));
        assertTrue(list.pointerMove(trackX, list.bounds().y() + 30f));
        assertTrue(list.scroll() > 0f, "dragging the thumb down must scroll the list");
        assertTrue(list.pointerUp(trackX, list.bounds().y() + 30f));
        assertTrue(list.scroll() > 0f);
        assertEquals(0f, new OreVirtualList<>(context, RowHeightPolicy.FIXED, 13f, List.of("only"),
                (rowContext, value) -> new OreLabel(rowContext, new LiteralText(value),
                        TypeRole.CAPTION, LabelOverflow.CLIP, 150)).scroll());
    }
}