package dev.oreui.components;

import dev.oreui.components.layout.ColumnSpec;
import dev.oreui.components.layout.NavItem;
import dev.oreui.components.layout.NavSpec;
import dev.oreui.components.layout.PageLayout;
import dev.oreui.components.layout.Section;
import dev.oreui.components.layout.SidebarItem;
import dev.oreui.components.layout.SidebarSpec;
import dev.oreui.core.geom.Rect2f;
import dev.oreui.theme.SizeToken;
import dev.oreui.theme.Space;
import dev.oreui.theme.TypeRole;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PageLayoutTest {
    @Test
    void topNavBuildsBarAboveContent() {
        ComponentContext context = TestFixtures.context();
        OreWidget content = label(context, "content");
        OreWidget root = PageLayout.topNav(context,
                NavSpec.of("Brand", List.of(NavItem.of("Home", () -> {
                }))), content);

        assertInstanceOf(OreSurface.class, root);
        assertEquals(2, root.children().size());
        OreWidget bar = root.children().get(0);
        assertEquals(2, bar.children().size());
        assertTrue(bar.style().height() > 0f);
    }

    @Test
    void sidebarUsesTokenWidthAndFlexibleContent() {
        ComponentContext context = TestFixtures.context();
        OreWidget root = PageLayout.sidebar(context,
                SidebarSpec.of("Menu", List.of(SidebarItem.of("A", () -> {
                }))), label(context, "main"));

        assertEquals(2, root.children().size());
        OreWidget side = root.children().get(0);
        assertEquals(SizeToken.TAB_STRIP_WIDTH.value(), side.style().width(), 0.01f);
        assertEquals(1f, root.children().get(1).style().flexGrow(), 0.01f);
    }

    @Test
    void singlePageStacksSectionsInsideScrollPane() {
        ComponentContext context = TestFixtures.context();
        OreWidget root = PageLayout.singlePage(context, List.of(
                Section.of("One", label(context, "a")),
                Section.of("Two", label(context, "b")),
                Section.of("Three", label(context, "c")),
                Section.of("Four", label(context, "d")),
                Section.of("Five", label(context, "e")),
                Section.of("Six", label(context, "f")),
                Section.of("Seven", label(context, "g")),
                Section.of("Eight", label(context, "h"))));

        OreScrollPane pane = assertInstanceOf(OreScrollPane.class, root);
        assertEquals(16, pane.content().children().size());
        ComponentTree tree = new ComponentTree(root);
        tree.layout(new Rect2f(0f, 0f, 320f, 120f));
        tree.layout(new Rect2f(0f, 0f, 320f, 120f));
        assertTrue(pane.content().bounds().height() > 120f,
                "contentHeight=" + pane.content().bounds().height());
        assertTrue(pane.keyPressed(KeyCodes.PAGE_DOWN, 0));
        assertTrue(pane.scrollY() > 0f);
    }

    @Test
    void columnsHonourFixedWidthAndWeights() {
        ComponentContext context = TestFixtures.context();
        OreWidget root = PageLayout.columns(context, List.of(
                ColumnSpec.fixed(label(context, "fixed"), SizeToken.TAB_WIDTH_SM),
                ColumnSpec.flex(label(context, "one"), 1),
                ColumnSpec.flex(label(context, "two"), 2)));
        ComponentTree tree = new ComponentTree(root);
        tree.layout(new Rect2f(0f, 0f, 420f, 100f));

        OreWidget fixed = root.children().get(0);
        OreWidget one = root.children().get(1);
        OreWidget two = root.children().get(2);
        assertEquals(SizeToken.TAB_WIDTH_SM.value(), fixed.bounds().width(), 0.5f);
        assertTrue(two.bounds().width() > one.bounds().width());
    }

    @Test
    void tabViewContentVariantAndPaddingAreConfigurable() {
        ComponentContext context = TestFixtures.context();
        OreTabView view = new OreTabView(context, OreTabs.TabPlacement.TOP)
                .setContentVariant(SurfaceVariant.PANEL)
                .setContentPadding(Space.MD);

        assertEquals(Space.MD.value(), view.content().style().padding().top(), 0.01f);
        assertEquals(Space.MD.value(), view.content().style().padding().left(), 0.01f);
    }

    private static OreLabel label(ComponentContext context, String text) {
        return new OreLabel(context, TestFixtures.text(text), TypeRole.BODY, LabelOverflow.CLIP, 100);
    }
}