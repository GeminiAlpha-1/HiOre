package dev.hiore.components;

import dev.hiore.api.SceneSize;
import dev.hiore.components.platform.IInputEvent;
import dev.hiore.components.platform.InputEvent;
import dev.hiore.components.scene.SceneBuilder;
import dev.hiore.core.geom.Rect2f;
import dev.hiore.layout.LayoutStyle;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModalRoutingTest {
    private static final Rect2f VIEW = new Rect2f(0, 0, 400, 300);
    private static final InputEvent ESC = new InputEvent(IInputEvent.Kind.KEY_DOWN, 0, 0, KeyCodes.ESCAPE, 0, 0);
    private final ComponentContext context = TestFixtures.context();
    private final ComponentTree tree = new ComponentTree(new OreBox(context));
    private final OverlayManager stack = tree.overlayManager();
    private final OreDropdown dropdown = new OreDropdown(context, DropdownSize.STANDARD,
            List.of(new LiteralText("A"), new LiteralText("B")));
    private final OreModal modal = new OreModal(context, new LiteralText("M"), dropdown, 220, 140);

    private void open() {
        modal.setOpen(true);
        stack.push(modal, OverlayManager.Layer.MODAL);
        tree.layout(VIEW);
        tree.update(1);
    }

    private static InputEvent click(float x, float y) {
        return new InputEvent(IInputEvent.Kind.POINTER_DOWN, x, y, 0, 0, 0);
    }

    @Test
    void mixedStackUsesVisibleOrderInBothDirections() {
        open();
        OreModSwitcherDrawer drawer = new OreModSwitcherDrawer(context, List.of(), null, null);
        drawer.setOpen(true);
        stack.push(drawer, OverlayManager.Layer.MODAL);
        assertTrue(tree.dispatch(click(399, 299)));
        assertFalse(drawer.isOpen());
        assertSame(modal, stack.topModal());
        drawer.setOpen(true);
        stack.push(drawer, OverlayManager.Layer.MODAL);
        stack.push(modal, OverlayManager.Layer.MODAL);
        assertTrue(tree.dispatch(click(399, 299)));
        assertFalse(modal.isOpen());
        assertTrue(drawer.isOpen());
        assertTrue(tree.dispatch(ESC));
        assertFalse(drawer.isOpen());
    }

    @Test
    void innerMenuPaintsAndSelects() {
        open();
        TestRenderContext target = new TestRenderContext();
        tree.renderForeground(target);
        int closed = target.textCount();
        dropdown.setOpen(true);
        tree.renderForeground(target);
        assertEquals(closed * 2 + 2, target.textCount());
        Rect2f menu = dropdown.overlayManager().top().bounds();
        assertTrue(tree.dispatch(click(menu.x() + 5, menu.bottom() - 5)));
        assertEquals(1, dropdown.selected());
        assertTrue(modal.isOpen());
        assertFalse(dropdown.isOpen());
    }

    @Test
    void escapeClosesInnerPopupBeforeModal() {
        open();
        dropdown.setOpen(true);
        assertTrue(tree.dispatch(ESC));
        assertTrue(modal.isOpen());
        assertFalse(dropdown.isOpen());
        assertTrue(stack.dispatch(ESC));
        assertFalse(modal.isOpen());
    }

    @Test
    void standaloneDropdownReopensWithOneClick() {
        ComponentTree standalone = new ComponentTree(dropdown);
        standalone.layout(VIEW);
        dropdown.setOpen(true);
        assertTrue(standalone.dispatch(ESC));
        assertFalse(dropdown.isOpen());
        assertTrue(standalone.dispatch(click(5, 5)));
        assertTrue(dropdown.isOpen());
    }

    @Test
    void sceneModalIsMountedOnceOutsideFlow() {
        var scene = SceneBuilder.create(SceneSize.MEDIUM).modal(ModalSize.CONFIRM_SM, "M", "B")
                .build().instantiate(context);
        scene.layout(VIEW);
        scene.update(1);
        assertTrue(scene.root().children().isEmpty());
        assertEquals(1, scene.tree().overlayManager().overlays().size());
        TestRenderContext target = new TestRenderContext();
        scene.tree().renderBackground(target);
        scene.tree().renderForeground(target);
        assertEquals(3, target.textCount());
        assertTrue(scene.tree().dispatch(ESC));
        assertNull(scene.tree().overlayManager().top());
        assertFalse(scene.tree().dispatch(ESC));
    }

    @Test
    void nestedSceneModalsPreserveDeclarationOrder() {
        var scene = SceneBuilder.create(SceneSize.MEDIUM)
                .group(LayoutStyle.Direction.COLUMN, SceneBuilder.column().modal(ModalSize.CONFIRM_SM, "A", "B"))
                .modal(ModalSize.DIALOG_MD, "C", "D").build().instantiate(context);
        scene.layout(VIEW);
        OverlayManager overlays = scene.tree().overlayManager();
        assertEquals(ModalSize.DIALOG_MD, overlays.topModal().modalSize());
        assertTrue(scene.tree().dispatch(ESC));
        assertEquals(ModalSize.CONFIRM_SM, overlays.topModal().modalSize());
        assertTrue(scene.tree().dispatch(click(399, 299)));
        assertNull(overlays.top());
    }

    @Test
    void resizedInnerMenuStaysInsideContent() {
        open();
        dropdown.setOpen(true);
        tree.layout(new Rect2f(10, 20, 280, 160));
        Rect2f menu = dropdown.overlayManager().top().bounds();
        assertTrue(menu.bottom() <= dropdown.bounds().bottom());
        assertTrue(menu.y() >= dropdown.bounds().y());
        assertTrue(tree.dispatch(click(menu.x() + 5, menu.y() + 5)));
        assertEquals(0, dropdown.selected());
        assertTrue(modal.isOpen());
    }
}
