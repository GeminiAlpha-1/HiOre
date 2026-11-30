package dev.oreui.components;

import dev.oreui.components.platform.IInputEvent;
import dev.oreui.components.platform.InputEvent;
import dev.oreui.core.geom.Rect2f;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PopupDismissTest {
    @Test
    void dropdownClosesOnOutsidePointerDown() {
        ComponentContext context = TestFixtures.context();
        OreSurface root = new OreSurface(context, SurfaceVariant.PANEL);
        TestFixtures.fillSurface(context, root, 854, 480);
        OreDropdown dropdown = new OreDropdown(context, DropdownSize.STANDARD,
                List.of(TestFixtures.text("Alpha"), TestFixtures.text("Beta")));
        dropdown.style().width(390f).height(20f);
        root.addChild(dropdown);
        ComponentTree tree = new ComponentTree(root);
        tree.layout(new Rect2f(0f, 0f, 854f, 480f));

        dropdown.setOpen(true);
        assertTrue(dropdown.isOpen());
        assertTrue(tree.dispatch(new InputEvent(IInputEvent.Kind.POINTER_DOWN, 800f, 450f, 0, 0, '\0')));
        assertFalse(dropdown.isOpen());
    }

    @Test
    void contextMenuClosesOutsideAndRemembersSelection() {
        ComponentContext context = TestFixtures.context();
        OreSurface root = new OreSurface(context, SurfaceVariant.PANEL);
        TestFixtures.fillSurface(context, root, 854, 480);
        int[] actions = {0};
        OreContextMenu menu = new OreContextMenu(context, List.of(
                new ContextMenuEntry(TestFixtures.text("Rename"), false, () -> actions[0]++),
                new ContextMenuEntry(TestFixtures.text("Delete"), true, () -> actions[0]++)));
        root.addChild(menu);
        ComponentTree tree = new ComponentTree(root);
        tree.layout(new Rect2f(0f, 0f, 854f, 480f));

        menu.open(100f, 100f);
        assertTrue(menu.isOpen());
        assertTrue(tree.dispatch(new InputEvent(IInputEvent.Kind.POINTER_DOWN, 800f, 450f, 0, 0, '\0')));
        assertFalse(menu.isOpen());

        menu.open(100f, 100f);
        assertTrue(tree.dispatch(new InputEvent(IInputEvent.Kind.POINTER_DOWN, 105f, 105f, 0, 0, '\0')));
        assertFalse(menu.isOpen());
        assertEquals(1, actions[0]);
        assertEquals(0, menu.selectedIndex());
    }

}