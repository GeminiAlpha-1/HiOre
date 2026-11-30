package dev.oreui.components;

import dev.oreui.core.geom.Rect2f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OreScrollPaneTest {
    @Test
    void fixedContentHeightSurvivesParentShrink() {
        ComponentContext context = TestFixtures.context();
        OreSurface content = new OreSurface(context, SurfaceVariant.CARD);
        content.style().width(390f).height(90f);
        content.addChild(new OreLabel(context, TestFixtures.text("row"),
                dev.oreui.theme.TypeRole.CAPTION, LabelOverflow.CLIP, 350));
        OreScrollPane pane = new OreScrollPane(context, content, ScrollBarPolicy.ALWAYS);
        pane.style().width(390f).height(40f);
        ComponentTree tree = new ComponentTree(pane);

        tree.layout(new Rect2f(0f, 0f, 390f, 40f));
        tree.layout(new Rect2f(0f, 0f, 390f, 40f));

        assertEquals(40f, pane.bounds().height(), 0.5f);
        assertEquals(90f, content.bounds().height(), 0.5f);
    }
}