package dev.oreui.components;

import dev.oreui.core.geom.Rect2f;
import dev.oreui.theme.TypeRole;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OreTabViewTest {
    @Test
    void switchingPagesKeepsPageObjectsAndNestedChildren() {
        ComponentContext context = TestFixtures.context();
        OreTabView view = view(context, OreTabs.TabPlacement.TOP);
        OreSurface first = page(context, "First");
        OreLabel marker = new OreLabel(context, TestFixtures.text("marker"), TypeRole.BODY,
                LabelOverflow.CLIP, 80);
        first.addChild(marker);
        OreSurface second = page(context, "Second");

        view.addPage(TestFixtures.text("One"), first);
        view.addPage(TestFixtures.text("Two"), second);
        ComponentTree tree = new ComponentTree(view);
        layout(tree, 320f, 200f);

        assertSame(first, view.content().children().get(0));
        assertTrue(first.children().contains(marker));

        view.select(1);
        layout(tree, 320f, 200f);
        assertSame(second, view.content().children().get(0));
        assertTrue(first.children().contains(marker));

        view.select(0);
        layout(tree, 320f, 200f);
        assertSame(first, view.content().children().get(0));
        assertTrue(first.children().contains(marker));
        assertSame(view.content(), first.parent());
    }

    @Test
    void closeButtonRemovesPageAndSelectsNeighbour() {
        ComponentContext context = TestFixtures.context();
        OreTabView view = view(context, OreTabs.TabPlacement.TOP);
        view.addPage(TestFixtures.text("One"), page(context, "One"));
        view.addPage(TestFixtures.text("Two"), page(context, "Two"));
        view.setCloseable(true);
        ComponentTree tree = new ComponentTree(view);
        layout(tree, 320f, 200f);

        OreTabs tabs = view.tabStrip();
        float x = tabs.bounds().x() + tabs.bounds().width() * 0.5f - 12f;
        float y = tabs.bounds().y() + tabs.bounds().height() * 0.5f;
        assertTrue(tabs.pointerDown(x, y));

        assertEquals(1, view.pageCount());
        assertEquals(0, view.selected());
        assertSame(view.page(0), view.content().children().get(0));
    }

    @Test
    void addButtonFiresCallback() {
        ComponentContext context = TestFixtures.context();
        OreTabView view = view(context, OreTabs.TabPlacement.TOP);
        view.addPage(TestFixtures.text("One"), page(context, "One"));
        AtomicInteger added = new AtomicInteger();
        view.setOnAdd(added::incrementAndGet);
        view.setAddButtonVisible(true);
        ComponentTree tree = new ComponentTree(view);
        layout(tree, 200f, 120f);

        OreTabs tabs = view.tabStrip();
        float x = tabs.bounds().right() - 10f;
        float y = tabs.bounds().y() + tabs.bounds().height() * 0.5f;
        assertTrue(tabs.pointerDown(x, y));
        assertEquals(1, added.get());
    }

    @Test
    void keyboardSelectsAndVerticalTabsUseUpDown() {
        ComponentContext context = TestFixtures.context();
        OreTabView view = view(context, OreTabs.TabPlacement.LEFT);
        view.addPage(TestFixtures.text("One"), page(context, "One"));
        view.addPage(TestFixtures.text("Two"), page(context, "Two"));
        ComponentTree tree = new ComponentTree(view);
        layout(tree, 320f, 200f);

        assertTrue(view.tabStrip().keyPressed(KeyCodes.DOWN, 0));
        assertEquals(1, view.selected());
        assertTrue(view.tabStrip().keyPressed(KeyCodes.UP, 0));
        assertEquals(0, view.selected());
    }

    @Test
    void tabStripKeepsItsHeightAndPrecedesContent() {
        ComponentContext context = TestFixtures.context();
        OreTabView view = view(context, OreTabs.TabPlacement.TOP);
        view.addPage(TestFixtures.text("One"), page(context, "One"));
        view.addPage(TestFixtures.text("Two"), page(context, "Two"));
        ComponentTree tree = new ComponentTree(view);
        layout(tree, 390f, 150f);
        layout(tree, 390f, 150f);

        OreTabs tabs = view.tabStrip();
        assertEquals(24f, tabs.bounds().height(), 0.5f);
        assertTrue(tabs.bounds().bottom() <= view.content().bounds().y() + 0.5f);
    }

    @Test
    void verticalTabStripKeepsItsWidthAndPrecedesContent() {
        ComponentContext context = TestFixtures.context();
        OreTabView view = view(context, OreTabs.TabPlacement.LEFT);
        view.addPage(TestFixtures.text("One"), page(context, "One"));
        ComponentTree tree = new ComponentTree(view);
        layout(tree, 390f, 150f);
        layout(tree, 390f, 150f);

        OreTabs tabs = view.tabStrip();
        assertEquals(140f, tabs.bounds().width(), 0.5f);
        assertTrue(tabs.bounds().right() <= view.content().bounds().x() + 0.5f);
    }

    @Test
    void closeableIconTabsWithAddButtonRenderWithoutQuarantine() {
        ComponentContext context = TestFixtures.context();
        OreTabView view = new OreTabView(context, OreTabs.TabPlacement.TOP);
        view.style().width(390f).height(150f);
        view.setMetrics(OreTabs.TabMetrics.fixed(120, 24));
        view.addPage(new OreTabs.Tab(TestFixtures.text("One"), OreIcons.SEARCH, false),
                page(context, "One"));
        view.addPage(new OreTabs.Tab(TestFixtures.text("Two"), OreIcons.DOT, false),
                page(context, "Two"));
        view.setCloseable(true);
        view.setAddButtonVisible(true);
        ComponentTree tree = new ComponentTree(view);
        layout(tree, 390f, 150f);

        TestRenderContext ctx = new TestRenderContext();
        tree.renderBackground(ctx);
        tree.renderForeground(ctx);

        assertFalse(view.tabStrip().isQuarantined(),
                () -> "tab strip quarantined: " + view.tabStrip().failure());
    }

    @Test
    void fixedSizingScrollsAndRendersWithoutThrowing() {
        ComponentContext context = TestFixtures.context();
        OreTabView view = view(context, OreTabs.TabPlacement.TOP);
        for (int i = 0; i < 6; i++) {
            view.addPage(TestFixtures.text("Tab " + i), page(context, "Page " + i));
        }
        view.setSizing(OreTabs.TabSizing.FIXED);
        view.setMetrics(OreTabs.TabMetrics.fixed(90, 24));
        view.setTextOrientation(OreTabs.TabTextOrientation.VERTICAL);
        ComponentTree tree = new ComponentTree(view);
        layout(tree, 320f, 200f);

        assertTrue(view.tabStrip().wheel(-1));
        tree.renderBackground(new TestRenderContext());
        tree.renderForeground(new TestRenderContext());
    }

    @Test
    void autoSizingAndIconTabsAreUsable() {
        ComponentContext context = TestFixtures.context();
        OreTabView view = view(context, OreTabs.TabPlacement.LEFT);
        view.addPage(new OreTabs.Tab(TestFixtures.text("Settings"), OreIcons.SEARCH, false),
                page(context, "Settings"));
        view.addPage(TestFixtures.text("Advanced"), page(context, "Advanced"));
        view.setSizing(OreTabs.TabSizing.AUTO);
        ComponentTree tree = new ComponentTree(view);
        layout(tree, 320f, 200f);

        tree.renderBackground(new TestRenderContext());
        tree.renderForeground(new TestRenderContext());
        assertEquals(2, view.tabStrip().tabCount());
    }

    private static OreTabView view(ComponentContext context, OreTabs.TabPlacement placement) {
        OreTabView view = new OreTabView(context, placement);
        view.style().width(320f).height(200f);
        return view;
    }

    private static OreSurface page(ComponentContext context, String label) {
        OreSurface page = new OreSurface(context, SurfaceVariant.CARD);
        page.addChild(new OreLabel(context, TestFixtures.text(label), TypeRole.BODY,
                LabelOverflow.ELLIPSIS, 120));
        return page;
    }

    private static void layout(ComponentTree tree, float width, float height) {
        tree.layout(new Rect2f(0f, 0f, width, height));
    }
}