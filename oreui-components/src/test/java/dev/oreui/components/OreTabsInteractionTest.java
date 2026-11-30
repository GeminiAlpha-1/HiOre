package dev.oreui.components;

import dev.oreui.components.platform.IInputEvent;
import dev.oreui.components.platform.IRenderContext;
import dev.oreui.components.platform.IText;
import dev.oreui.components.platform.InputEvent;
import dev.oreui.core.geom.Rect2f;
import dev.oreui.theme.ColorRole;
import dev.oreui.theme.SizeToken;
import dev.oreui.theme.Space;
import dev.oreui.theme.TypeRole;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regression tests for the close-button hit region and the vertical-tab text budget (issue 12):
 * only the drawn close glyph may close a tab, and a vertical tab label must use the strip width so
 * it is not collapsed to an ellipsis when there is clearly room for the text.
 */
class OreTabsInteractionTest {

    @Test
    void verticalCloseIconClosesTab() {
        ComponentContext context = TestFixtures.context();
        OreTabView view = verticalView(context, 2);
        ComponentTree tree = new ComponentTree(view);
        layout(tree);

        OreTabs tabs = view.tabStrip();
        Rect2f b = copy(tabs.bounds());
        float length = b.height() / 2f;
        float iconX = b.x() + b.width() - Space.SM.value() - SizeToken.ICON_SM.value();
        float iconY = b.y() + (length - SizeToken.ICON_SM.value()) * 0.5f;
        float cx = iconX + SizeToken.ICON_SM.value() * 0.5f;
        float cy = iconY + SizeToken.ICON_SM.value() * 0.5f;

        assertTrue(tabs.pointerDown(cx, cy));
        assertEquals(1, view.pageCount());
    }

    @Test
    void verticalTabBodyDoesNotClose() {
        ComponentContext context = TestFixtures.context();
        OreTabView view = verticalView(context, 2);
        ComponentTree tree = new ComponentTree(view);
        layout(tree);

        OreTabs tabs = view.tabStrip();
        Rect2f b = copy(tabs.bounds());
        float length = b.height() / 2f;
        // Bottom slab of the first tab that the old hit test treated as the close button while the
        // pointer is nowhere near the glyph.
        float bodyX = b.x() + 20f;
        float bodyY = b.y() + length - Space.SM.value() - SizeToken.ICON_SM.value() + 4f;

        assertTrue(tabs.pointerDown(bodyX, bodyY));
        assertEquals(2, view.pageCount(), "clicking the tab body must not close it");
        assertEquals(0, view.selected());
    }

    @Test
    void horizontalTabBodyDoesNotClose() {
        ComponentContext context = TestFixtures.context();
        OreTabView view = new OreTabView(context, OreTabs.TabPlacement.TOP);
        view.style().width(320f).height(200f);
        for (int i = 0; i < 2; i++) {
            view.addPage(TestFixtures.text("Tab " + i), page(context, "P" + i));
        }
        view.setCloseable(true);
        ComponentTree tree = new ComponentTree(view);
        tree.layout(new Rect2f(0f, 0f, 320f, 200f));

        OreTabs tabs = view.tabStrip();
        Rect2f b = copy(tabs.bounds());
        float length = b.width() / 2f;
        // x aligns with the close column but y is above the centred icon: old code closed here.
        float clickX = b.x() + length - Space.SM.value() - SizeToken.ICON_SM.value()
                + SizeToken.ICON_SM.value() * 0.5f;
        float clickY = b.y() + 1f;

        assertTrue(tabs.pointerDown(clickX, clickY));
        assertEquals(2, view.pageCount(), "clicking the tab body must not close it");
    }

    @Test
    void verticalTabsShowLabelWhenStripHasRoom() {
        ComponentContext context = TestFixtures.context();
        OreTabView view = new OreTabView(context, OreTabs.TabPlacement.LEFT);
        view.style().width(320f).height(200f);
        for (int i = 0; i < 8; i++) {
            view.addPage(TestFixtures.text("设置"), page(context, "P" + i));
        }
        ComponentTree tree = new ComponentTree(view);
        tree.layout(new Rect2f(0f, 0f, 320f, 200f));

        List<String> texts = new ArrayList<>();
        IRenderContext ctx = new CapturingRenderContext(texts);
        tree.renderBackground(ctx);
        tree.renderForeground(ctx);

        assertTrue(texts.stream().anyMatch(s -> s.contains("设置")),
                () -> "vertical tab label was truncated to an ellipsis: " + texts);
    }

    @Test
    void pointerMoveUpdatesHoveredTabWithoutCapture() {
        ComponentContext context = TestFixtures.context();
        OreTabView view = horizontalView(context, 3);
        ComponentTree tree = new ComponentTree(view);
        layout(tree);
        OreTabs tabs = view.tabStrip();
        float x = tabCenterX(tabs, 1, 3);
        float y = tabs.bounds().y() + tabs.bounds().height() * 0.5f;

        tree.dispatch(new InputEvent(IInputEvent.Kind.POINTER_MOVE, x, y, 0, 0, '\0'));

        assertEquals(1, tabs.hoveredTab());
    }

    @Test
    void selectingAnotherTabDoesNotLeaveStaleHoverFill() {
        ComponentContext context = TestFixtures.context();
        OreTabView view = horizontalView(context, 3);
        ComponentTree tree = new ComponentTree(view);
        layout(tree);
        OreTabs tabs = view.tabStrip();
        float y = tabs.bounds().y() + tabs.bounds().height() * 0.5f;

        tree.dispatch(new InputEvent(IInputEvent.Kind.POINTER_MOVE,
                tabCenterX(tabs, 0, 3), y, 0, 0, '\0'));
        assertEquals(0, tabs.hoveredTab());
        assertTrue(tabs.pointerDown(tabCenterX(tabs, 1, 3), y));
        assertEquals(1, tabs.selected());
        assertEquals(1, tabs.hoveredTab());

        FillCapture capture = new FillCapture();
        tabs.renderBackground(capture);
        int hoverColor = context.theme().color(ColorRole.SURFACE_RAISED_HOVER);
        float tab0Start = tabs.bounds().x();
        float tab0Right = tab0Start + tabs.bounds().width() / 3f;
        assertFalse(capture.hasFill(hoverColor, tab0Start, tab0Right),
                "inactive tab kept the previous hover fill after switching");
    }

    private static OreTabView horizontalView(ComponentContext context, int pages) {
        OreTabView view = new OreTabView(context, OreTabs.TabPlacement.TOP);
        view.style().width(320f).height(200f);
        for (int i = 0; i < pages; i++) {
            view.addPage(TestFixtures.text("Tab " + i), page(context, "P" + i));
        }
        return view;
    }

    private static float tabCenterX(OreTabs tabs, int index, int count) {
        Rect2f b = tabs.bounds();
        return b.x() + (index + 0.5f) * b.width() / count;
    }

    private static OreTabView verticalView(ComponentContext context, int pages) {
        OreTabView view = new OreTabView(context, OreTabs.TabPlacement.LEFT);
        view.style().width(320f).height(200f);
        for (int i = 0; i < pages; i++) {
            view.addPage(TestFixtures.text("Tab " + i), page(context, "P" + i));
        }
        view.setCloseable(true);
        return view;
    }

    private static OreSurface page(ComponentContext context, String label) {
        OreSurface page = new OreSurface(context, SurfaceVariant.CARD);
        page.addChild(new OreLabel(context, TestFixtures.text(label), TypeRole.BODY,
                LabelOverflow.ELLIPSIS, 120));
        return page;
    }

    private static void layout(ComponentTree tree) {
        tree.layout(new Rect2f(0f, 0f, 320f, 200f));
    }

    private static Rect2f copy(Rect2f r) {
        return new Rect2f(r.x(), r.y(), r.width(), r.height());
    }

    private static final class CapturingRenderContext implements IRenderContext {
        private final List<String> texts;

        private CapturingRenderContext(List<String> texts) {
            this.texts = texts;
        }

        @Override
        public void begin() {
        }

        @Override
        public void end() {
        }

        @Override
        public void submitPixelRect(Rect2f rect, int argb) {
        }

        @Override
        public void submitSdfRect(Rect2f rect, int argb, float radius, float border) {
        }

        @Override
        public void submitText(IText text, float x, float y, TypeRole role, ColorRole color) {
            texts.add(text.key());
        }

        @Override
        public void pushClip(Rect2f rect) {
        }

        @Override
        public void popClip() {
        }

        @Override
        public void pushTransform(float translateX, float translateY, float scale) {
        }

        @Override
        public void popTransform() {
        }

        @Override
        public void pushOpacity(float alpha) {
        }

        @Override
        public void popOpacity() {
        }
    }

    private static final class FillCapture implements IRenderContext {
        private final List<Rect2f> rects = new ArrayList<>();
        private final List<Integer> colors = new ArrayList<>();

        private boolean hasFill(int argb, float fromX, float toX) {
            for (int i = 0; i < rects.size(); i++) {
                if (colors.get(i) == argb) {
                    Rect2f rect = rects.get(i);
                    if (rect.x() >= fromX - 0.5f && rect.x() < toX - 0.5f) {
                        return true;
                    }
                }
            }
            return false;
        }

        @Override
        public void begin() {
        }

        @Override
        public void end() {
        }

        @Override
        public void submitPixelRect(Rect2f rect, int argb) {
            rects.add(new Rect2f(rect.x(), rect.y(), rect.width(), rect.height()));
            colors.add(argb);
        }

        @Override
        public void submitSdfRect(Rect2f rect, int argb, float radius, float border) {
        }

        @Override
        public void submitText(IText text, float x, float y, TypeRole role, ColorRole color) {
        }

        @Override
        public void pushClip(Rect2f rect) {
        }

        @Override
        public void popClip() {
        }

        @Override
        public void pushTransform(float translateX, float translateY, float scale) {
        }

        @Override
        public void popTransform() {
        }

        @Override
        public void pushOpacity(float alpha) {
        }

        @Override
        public void popOpacity() {
        }
    }
}