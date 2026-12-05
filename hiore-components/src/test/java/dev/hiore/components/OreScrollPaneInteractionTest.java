package dev.hiore.components;

import dev.hiore.components.platform.IInputEvent;
import dev.hiore.components.platform.InputEvent;
import dev.hiore.core.geom.Rect2f;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regression tests for the scroll-offset input bug (P46): controls that only become visible after
 * scrolling must still receive pointer events, i.e. hit-testing and dispatch must use the same
 * translation the renderer applies.
 */
class OreScrollPaneInteractionTest {

    private static final int ROW_COUNT = 10;

    @Test
    void scrolledInToggleActivatesOnClick() {
        ComponentContext context = TestFixtures.context();
        OreSurface content = new OreSurface(context, SurfaceVariant.CARD);
        List<OreToggle> toggles = new ArrayList<>();
        for (int i = 0; i < ROW_COUNT; i++) {
            OreToggle toggle = new OreToggle(context);
            content.addChild(toggle);
            toggles.add(toggle);
        }
        OreScrollPane pane = new OreScrollPane(context, content, ScrollBarPolicy.ALWAYS);
        pane.style().width(200f).height(60f);
        ComponentTree tree = new ComponentTree(pane);
        tree.layout(new Rect2f(0f, 0f, 200f, 60f));
        tree.layout(new Rect2f(0f, 0f, 200f, 60f));

        assertTrue(content.bounds().height() > pane.bounds().height(),
                "content must overflow the viewport for this scenario");
        pane.scrollBy(content.bounds().height());
        float scrollY = pane.scrollY();
        assertTrue(scrollY > 0f, "pane must actually scroll");

        OreToggle last = toggles.get(ROW_COUNT - 1);
        float screenX = last.bounds().x() + last.bounds().width() * 0.5f;
        float screenY = last.bounds().y() - scrollY + last.bounds().height() * 0.5f;
        assertTrue(screenY >= pane.bounds().y() && screenY < pane.bounds().bottom(),
                "the last toggle must be inside the viewport after scrolling to the bottom");

        boolean before = last.isOn();
        assertTrue(tree.dispatch(pointerDown(screenX, screenY)));
        assertTrue(tree.dispatch(pointerUp(screenX, screenY)));
        assertTrue(last.isOn() != before, "clicking a scrolled-in toggle must toggle it");
    }

    @Test
    void scrolledInButtonFiresAction() {
        ComponentContext context = TestFixtures.context();
        OreSurface content = new OreSurface(context, SurfaceVariant.CARD);
        List<OreButton> buttons = new ArrayList<>();
        boolean[] fired = {false};
        for (int i = 0; i < ROW_COUNT; i++) {
            boolean isLast = i == ROW_COUNT - 1;
            OreButton button = new OreButton(context, dev.hiore.theme.ButtonVariant.PRIMARY,
                    ControlSize.MD, TestFixtures.text("row " + i), () -> {
                        if (isLast) {
                            fired[0] = true;
                        }
                    });
            button.style().width(150f);
            content.addChild(button);
            buttons.add(button);
        }
        OreScrollPane pane = new OreScrollPane(context, content, ScrollBarPolicy.ALWAYS);
        pane.style().width(200f).height(60f);
        ComponentTree tree = new ComponentTree(pane);
        tree.layout(new Rect2f(0f, 0f, 200f, 60f));
        tree.layout(new Rect2f(0f, 0f, 200f, 60f));

        pane.scrollBy(content.bounds().height());
        float scrollY = pane.scrollY();

        OreButton last = buttons.get(ROW_COUNT - 1);
        float screenX = last.bounds().x() + last.bounds().width() * 0.5f;
        float screenY = last.bounds().y() - scrollY + last.bounds().height() * 0.5f;

        assertFalse(fired[0]);
        assertTrue(tree.dispatch(pointerDown(screenX, screenY)));
        assertTrue(tree.dispatch(pointerUp(screenX, screenY)));
        assertTrue(fired[0], "clicking a scrolled-in button must run its action");
    }

    @Test
    void topControlStillClicksWhenNotScrolled() {
        ComponentContext context = TestFixtures.context();
        OreSurface content = new OreSurface(context, SurfaceVariant.CARD);
        List<OreToggle> toggles = new ArrayList<>();
        for (int i = 0; i < ROW_COUNT; i++) {
            OreToggle toggle = new OreToggle(context);
            content.addChild(toggle);
            toggles.add(toggle);
        }
        OreScrollPane pane = new OreScrollPane(context, content, ScrollBarPolicy.ALWAYS);
        pane.style().width(200f).height(60f);
        ComponentTree tree = new ComponentTree(pane);
        tree.layout(new Rect2f(0f, 0f, 200f, 60f));
        tree.layout(new Rect2f(0f, 0f, 200f, 60f));

        OreToggle first = toggles.get(0);
        float screenX = first.bounds().x() + first.bounds().width() * 0.5f;
        float screenY = first.bounds().y() + first.bounds().height() * 0.5f;
        boolean before = first.isOn();
        assertTrue(tree.dispatch(pointerDown(screenX, screenY)));
        assertTrue(tree.dispatch(pointerUp(screenX, screenY)));
        assertTrue(first.isOn() != before, "an unscrolled control must remain clickable");
    }

    private static InputEvent pointerDown(float x, float y) {
        return new InputEvent(IInputEvent.Kind.POINTER_DOWN, x, y, 0, 0, '\0');
    }

    private static InputEvent pointerUp(float x, float y) {
        return new InputEvent(IInputEvent.Kind.POINTER_UP, x, y, 0, 0, '\0');
    }
}