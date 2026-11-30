package dev.oreui.components;

import dev.oreui.components.platform.IInputEvent;
import dev.oreui.components.platform.InputEvent;
import dev.oreui.components.platform.IRenderContext;
import dev.oreui.core.geom.Rect2f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WidgetFaultIsolationTest {
    @Test
    void updateFailureQuarantinesOnlyFailingWidget() {
        ComponentContext context = TestFixtures.context();
        FaultyWidget faulty = new FaultyWidget(context, FaultPhase.UPDATE);
        ProbeWidget probe = new ProbeWidget(context);
        ComponentTree tree = tree(faulty, probe);

        tree.update(1f);

        assertTrue(probe.updated);
        assertTrue(faulty.isQuarantined());
        assertEquals("update", faulty.failure().phase());
        assertEquals(1, tree.failures().size());
    }

    @Test
    void renderFailureDoesNotStopSiblings() {
        ComponentContext context = TestFixtures.context();
        FaultyWidget faulty = new FaultyWidget(context, FaultPhase.RENDER);
        ProbeWidget probe = new ProbeWidget(context);
        ComponentTree tree = tree(faulty, probe);

        tree.renderForeground(new TestRenderContext());

        assertTrue(probe.rendered);
        assertTrue(faulty.isQuarantined());
        assertEquals("renderForeground", faulty.failure().phase());
    }

    @Test
    void inputFailureIsIsolated() {
        ComponentContext context = TestFixtures.context();
        FaultyWidget faulty = new FaultyWidget(context, FaultPhase.INPUT);
        ProbeWidget probe = new ProbeWidget(context);
        ComponentTree tree = tree(faulty, probe);
        Rect2f bounds = faulty.bounds();

        boolean handled = tree.dispatch(new InputEvent(IInputEvent.Kind.POINTER_DOWN,
                bounds.x() + 1f, bounds.y() + 1f, 0, 0, 0));

        assertFalse(handled);
        assertTrue(faulty.isQuarantined());
        assertEquals("pointerDown", faulty.failure().phase());
        assertFalse(probe.clicked);
    }

    @Test
    void hitTestFailureQuarantinesOnlyFailingWidget() {
        ComponentContext context = TestFixtures.context();
        FaultyWidget faulty = new FaultyWidget(context, FaultPhase.HIT_TEST);
        ProbeWidget probe = new ProbeWidget(context);
        OreSurface root = new OreSurface(context, SurfaceVariant.PANEL);
        root.style().width(240f).height(180f);
        root.addChild(faulty);
        root.addChild(probe);
        ComponentTree tree = new ComponentTree(root);
        tree.layout(new Rect2f(0f, 0f, 240f, 180f));

        OreWidget hit = root.hitTest(faulty.bounds().x() + 1f, faulty.bounds().y() + 1f);

        assertTrue(faulty.isQuarantined());
        assertEquals("hitTest", faulty.failure().phase());
        assertEquals(root, hit);
        assertFalse(probe.clicked);
    }

    @Test
    void focusabilityFailureQuarantinesOnlyFailingWidget() {
        ComponentContext context = TestFixtures.context();
        FaultyWidget faulty = new FaultyWidget(context, FaultPhase.IS_FOCUSABLE);
        ProbeWidget probe = new ProbeWidget(context);
        ComponentTree tree = tree(faulty, probe);

        assertTrue(faulty.isQuarantined());
        assertEquals("isFocusable", faulty.failure().phase());
        assertEquals(1, tree.failures().size());

        Rect2f bounds = probe.bounds();
        assertTrue(tree.dispatch(new InputEvent(IInputEvent.Kind.POINTER_DOWN,
                bounds.x() + 1f, bounds.y() + 1f, 0, 0, 0)));
        assertTrue(probe.clicked);
    }

    @Test
    void hoverFailureIsIsolatedAndSiblingsStillHover() {
        ComponentContext context = TestFixtures.context();
        FaultyWidget faulty = new FaultyWidget(context, FaultPhase.HOVER);
        ProbeWidget probe = new ProbeWidget(context);
        ComponentTree tree = tree(faulty, probe);
        Rect2f faultyBounds = faulty.bounds();

        tree.dispatch(new InputEvent(IInputEvent.Kind.POINTER_MOVE,
                faultyBounds.x() + 1f, faultyBounds.y() + 1f, 0, 0, 0));

        assertTrue(faulty.isQuarantined());
        assertEquals("setHovered", faulty.failure().phase());

        Rect2f probeBounds = probe.bounds();
        tree.dispatch(new InputEvent(IInputEvent.Kind.POINTER_MOVE,
                probeBounds.x() + 1f, probeBounds.y() + 1f, 0, 0, 0));
        assertTrue(probe.hovered);
    }

    @Test
    void focusSetterFailureQuarantinesOnlyFailingWidget() {
        ComponentContext context = TestFixtures.context();
        FaultyWidget faulty = new FaultyWidget(context, FaultPhase.FOCUS);
        ProbeWidget probe = new ProbeWidget(context);
        ComponentTree tree = tree(faulty, probe);

        assertTrue(faulty.isQuarantined());
        assertEquals("setFocused", faulty.failure().phase());

        Rect2f bounds = probe.bounds();
        assertTrue(tree.dispatch(new InputEvent(IInputEvent.Kind.POINTER_DOWN,
                bounds.x() + 1f, bounds.y() + 1f, 0, 0, 0)));
        assertTrue(probe.clicked);
    }

    private static ComponentTree tree(FaultyWidget faulty, ProbeWidget probe) {
        OreSurface root = new OreSurface(faulty.context, SurfaceVariant.PANEL);
        root.style().width(240f).height(180f);
        root.addChild(faulty);
        root.addChild(probe);
        ComponentTree tree = new ComponentTree(root);
        tree.layout(new Rect2f(0f, 0f, 240f, 180f));
        return tree;
    }

    private enum FaultPhase {
        UPDATE,
        RENDER,
        INPUT,
        HIT_TEST,
        IS_FOCUSABLE,
        HOVER,
        FOCUS
    }

    private static final class FaultyWidget extends OreWidget {
        private final FaultPhase phase;

        private FaultyWidget(ComponentContext context, FaultPhase phase) {
            super(context);
            this.phase = phase;
            style().width(40f).height(20f);
        }

        @Override
        public void update(float deltaSeconds) {
            if (phase == FaultPhase.UPDATE) {
                throw new IllegalStateException("update failure");
            }
        }

        @Override
        public OreWidget hitTest(float x, float y) {
            if (phase == FaultPhase.HIT_TEST) {
                throw new IllegalStateException("hitTest failure");
            }
            return super.hitTest(x, y);
        }

        @Override
        public void renderForeground(IRenderContext ctx) {
            if (phase == FaultPhase.RENDER) {
                throw new IllegalStateException("render failure");
            }
        }

        @Override
        public boolean pointerDown(float x, float y) {
            if (phase == FaultPhase.INPUT) {
                throw new IllegalStateException("input failure");
            }
            return true;
        }

        @Override
        public boolean isFocusable() {
            if (phase == FaultPhase.IS_FOCUSABLE) {
                throw new IllegalStateException("isFocusable failure");
            }
            return phase == FaultPhase.FOCUS;
        }

        @Override
        public void setHovered(boolean hovered) {
            if (phase == FaultPhase.HOVER) {
                throw new IllegalStateException("setHovered failure");
            }
        }

        @Override
        public void setFocused(boolean focused) {
            if (phase == FaultPhase.FOCUS) {
                throw new IllegalStateException("setFocused failure");
            }
        }
    }

    private static final class ProbeWidget extends OreWidget {
        private boolean updated;
        private boolean rendered;
        private boolean clicked;
        private boolean hovered;

        private ProbeWidget(ComponentContext context) {
            super(context);
            style().width(40f).height(20f);
        }

        @Override
        public void setHovered(boolean hovered) {
            this.hovered = hovered;
        }

        @Override
        public void update(float deltaSeconds) {
            updated = true;
        }

        @Override
        public void renderForeground(IRenderContext ctx) {
            rendered = true;
        }

        @Override
        public boolean pointerDown(float x, float y) {
            clicked = true;
            return true;
        }
    }
}