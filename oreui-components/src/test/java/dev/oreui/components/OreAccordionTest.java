package dev.oreui.components;

import dev.oreui.components.platform.IRenderContext;
import dev.oreui.components.platform.IText;
import dev.oreui.core.geom.Rect2f;
import dev.oreui.theme.Border;
import dev.oreui.theme.ColorRole;
import dev.oreui.theme.TypeRole;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OreAccordionTest {

    @Test
    void rowsSpanWidthOnFirstLayout() {
        ComponentContext context = TestFixtures.context();
        OreAccordion accordion = new OreAccordion(context, AccordionMode.SINGLE);
        accordion.style().width(385f);

        OreSurface content = new OreSurface(context, SurfaceVariant.CARD);
        content.style().width(360f).height(24f);
        content.addChild(new OreLabel(context, TestFixtures.text("General content"),
                TypeRole.CAPTION, LabelOverflow.CLIP, 340));

        accordion.addSection(TestFixtures.text("General"), content);
        accordion.setExpanded(0, true);

        ComponentTree tree = new ComponentTree(accordion);
        tree.layout(new Rect2f(0f, 0f, 385f, 120f));

        float width = accordion.bounds().width();
        assertEquals(385f, width, 0.5f);
        // The cleared content width (360) must be stretched to the full width in the same pass
        // (issue 13); the frame is drawn on top of the row edges, so rows still span the full width.
        assertEquals(width, content.bounds().width(), 0.5f,
                "expanded content must span the width on the first layout");
        for (OreWidget child : accordion.children()) {
            assertEquals(width, child.bounds().width(), 0.5f,
                    "every row must span the width on the first layout");
        }
    }

    @Test
    void bottomBorderSitsBelowTheLastRowBackground() {
        ComponentContext context = TestFixtures.context();
        OreAccordion accordion = new OreAccordion(context, AccordionMode.SINGLE);
        accordion.style().width(385f);
        accordion.addSection(TestFixtures.text("General"),
                new OreSurface(context, SurfaceVariant.CARD));
        accordion.addSection(TestFixtures.text("Advanced"),
                new OreSurface(context, SurfaceVariant.CARD));
        ComponentTree tree = new ComponentTree(accordion);
        tree.layout(new Rect2f(0f, 0f, 385f, 120f));

        List<Rect2f> rects = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        tree.renderBackground(new CapturingContext(rects, colors));

        float width = accordion.bounds().width();
        float bottom = accordion.bounds().bottom();
        float t = Border.HAIRLINE.value();
        int borderColor = context.theme().color(ColorRole.BORDER_OUTER);
        int surfaceColor = context.theme().color(ColorRole.SURFACE_CARD);

        int borderIndex = -1;
        for (int i = 0; i < rects.size(); i++) {
            Rect2f rect = rects.get(i);
            if (colors.get(i) == borderColor
                    && Math.abs(rect.y() - (bottom - t)) < 0.5f
                    && rect.width() > width * 0.5f) {
                borderIndex = i;
                break;
            }
        }
        assertTrue(borderIndex >= 0, "the full-width bottom border rect must be submitted");
        float borderY = rects.get(borderIndex).y();

        // No SURFACE_CARD fill may cross into the border's row; that is what let MC 26.2's
        // bounding-box layering order the bottom border underneath the last row (issue 14).
        for (int i = 0; i < rects.size(); i++) {
            if (i == borderIndex || colors.get(i) != surfaceColor) {
                continue;
            }
            Rect2f rect = rects.get(i);
            assertTrue(rect.bottom() <= borderY + 0.01f,
                    "surface fill overlaps the bottom border row: " + rect + " vs border y=" + borderY);
        }
    }

    @Test
    void expandedContentDoesNotDrawItsOwnRootFrame() {
        ComponentContext context = TestFixtures.context();
        OreAccordion accordion = new OreAccordion(context, AccordionMode.SINGLE);
        accordion.style().width(385f);
        OreSurface content = new OreSurface(context, SurfaceVariant.CARD);
        content.style().height(24f);
        accordion.addSection(TestFixtures.text("General"), content);
        accordion.setExpanded(0, true);
        ComponentTree tree = new ComponentTree(accordion);
        tree.layout(new Rect2f(0f, 0f, 385f, 120f));

        List<Rect2f> rects = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        tree.renderBackground(new CapturingContext(rects, colors));

        int surfaceColor = context.theme().color(ColorRole.SURFACE_CARD);
        int contentFills = 0;
        for (int i = 0; i < rects.size(); i++) {
            Rect2f rect = rects.get(i);
            if (colors.get(i) == surfaceColor
                    && Math.abs(rect.y() - content.bounds().y()) < 0.5f
                    && rect.width() > accordion.bounds().width() * 0.9f) {
                contentFills++;
            }
        }
        // Only the accordion's own row fill covers the content row; the OreSurface content root must
        // not submit a second full-width background (which drew the double frame in issue 15).
        assertEquals(1, contentFills,
                () -> "content row should be filled once by the accordion, draws=" + rects);
        assertNotNull(content.bounds());
    }

    @Test
    void headerHighlightHugsTheBorderAboveEachRow() {
        ComponentContext context = TestFixtures.context();
        OreAccordion accordion = new OreAccordion(context, AccordionMode.SINGLE);
        accordion.style().width(385f);
        accordion.addSection(TestFixtures.text("General"),
                new OreSurface(context, SurfaceVariant.CARD));
        accordion.addSection(TestFixtures.text("Advanced"),
                new OreSurface(context, SurfaceVariant.CARD));
        ComponentTree tree = new ComponentTree(accordion);
        tree.layout(new Rect2f(0f, 0f, 385f, 120f));

        List<Rect2f> rects = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        tree.renderBackground(new CapturingContext(rects, colors));

        int bevelColor = context.theme().color(ColorRole.BEVEL_LIGHT);
        float t = Border.HAIRLINE.value();
        List<OreWidget> rows = accordion.children();
        for (int i = 0; i < rows.size(); i++) {
            float expectedY = rows.get(i).bounds().y() + (i == 0 ? t : 0f);
            boolean found = false;
            for (int j = 0; j < rects.size(); j++) {
                if (colors.get(j) == bevelColor && Math.abs(rects.get(j).y() - expectedY) < 0.5f) {
                    found = true;
                    break;
                }
            }
            // The highlight must sit on the row-fill top: the outer edge for the first row, or the
            // separator for later rows. A fixed y+t offset left a 1px gap under every separator
            // (issue 15, "下面这个中间空出了一行像素").
            assertTrue(found, "row " + i + " top highlight should start at y=" + expectedY);
        }
    }

    private static final class CapturingContext implements IRenderContext {
        private final List<Rect2f> rects;
        private final List<Integer> colors;

        private CapturingContext(List<Rect2f> rects, List<Integer> colors) {
            this.rects = rects;
            this.colors = colors;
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