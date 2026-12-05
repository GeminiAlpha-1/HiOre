package dev.hiore.components;

import dev.hiore.api.SceneSize;
import dev.hiore.components.platform.IInputEvent;
import dev.hiore.components.platform.InputEvent;
import dev.hiore.components.scene.SceneBuilder;
import dev.hiore.components.scene.SceneInstance;
import dev.hiore.core.geom.Rect2f;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies P47: declarative controls expose interaction callbacks (no more tree polling), and a
 * page-level scroll area fills the available height instead of being clipped to a fixed strip.
 */
class SceneCallbacksTest {
    private static final Rect2f VIEWPORT = new Rect2f(0f, 0f, 480f, 400f);

    @Test
    void toggleCallbackFiresOnClick() {
        ComponentContext context = TestFixtures.context();
        List<Boolean> fired = new ArrayList<>();
        SceneInstance instance = SceneBuilder.create(SceneSize.LARGE)
                .toggle(true, fired::add)
                .build().instantiate(context);
        ComponentTree tree = instance.tree();
        layout(tree);
        OreToggle toggle = find(tree.root(), OreToggle.class);
        assertNotNull(toggle);
        click(tree, toggle);
        assertEquals(List.of(false), fired);
        assertFalse(toggle.isOn());
    }

    @Test
    void sliderCallbackFiresOnDrag() {
        ComponentContext context = TestFixtures.context();
        List<Float> fired = new ArrayList<>();
        SceneInstance instance = SceneBuilder.create(SceneSize.LARGE)
                .slider(0.5f, fired::add)
                .build().instantiate(context);
        ComponentTree tree = instance.tree();
        layout(tree);
        OreSlider slider = find(tree.root(), OreSlider.class);
        assertNotNull(slider);
        Rect2f b = slider.bounds();
        float y = b.y() + b.height() * 0.5f;
        float quarter = b.x() + b.width() * 0.25f;
        tree.dispatch(pointer(IInputEvent.Kind.POINTER_DOWN, quarter, y));
        tree.dispatch(pointer(IInputEvent.Kind.POINTER_UP, quarter, y));
        assertFalse(fired.isEmpty(), "slider must report value changes via callback");
        assertEquals(0.25f, slider.value(), 0.02f);
    }

    @Test
    void keybindCallbackFiresOnCapture() {
        ComponentContext context = TestFixtures.context();
        List<Integer> fired = new ArrayList<>();
        SceneInstance instance = SceneBuilder.create(SceneSize.LARGE)
                .keybind(KeyConflictPolicy.WARN, KeyCodes.A, fired::add)
                .build().instantiate(context);
        ComponentTree tree = instance.tree();
        layout(tree);
        OreKeybind keybind = find(tree.root(), OreKeybind.class);
        assertNotNull(keybind);
        click(tree, keybind);
        assertTrue(keybind.isCapturing());
        tree.dispatch(new InputEvent(IInputEvent.Kind.KEY_DOWN, 0f, 0f, KeyCodes.C, 0, 0));
        assertFalse(keybind.isCapturing());
        assertEquals(List.of(KeyCodes.C), fired);
        assertEquals(KeyCodes.C, keybind.keyCode());
    }

    @Test
    void keybindEscapeCancelsWithoutCallback() {
        ComponentContext context = TestFixtures.context();
        List<Integer> fired = new ArrayList<>();
        SceneInstance instance = SceneBuilder.create(SceneSize.LARGE)
                .keybind(KeyConflictPolicy.WARN, KeyCodes.A, fired::add)
                .build().instantiate(context);
        ComponentTree tree = instance.tree();
        layout(tree);
        OreKeybind keybind = find(tree.root(), OreKeybind.class);
        assertNotNull(keybind);
        click(tree, keybind);
        assertTrue(keybind.isCapturing());
        tree.dispatch(new InputEvent(IInputEvent.Kind.KEY_DOWN, 0f, 0f, KeyCodes.ESCAPE, 0, 0));
        assertFalse(keybind.isCapturing());
        assertEquals(KeyCodes.A, keybind.keyCode(), "Esc must keep the previous binding");
        assertTrue(fired.isEmpty(), "Esc cancel must not fire the callback");
    }

    @Test
    void sceneScrollPaneFillsAvailableHeight() {
        ComponentContext context = TestFixtures.context();
        SceneBuilder content = SceneBuilder.column();
        for (int i = 0; i < 12; i++) {
            content.toggle(false);
        }
        SceneInstance instance = SceneBuilder.create(SceneSize.LARGE)
                .scrollPane(ScrollBarPolicy.ALWAYS, content)
                .build().instantiate(context);
        ComponentTree tree = instance.tree();
        Rect2f viewport = new Rect2f(0f, 0f, 480f, 240f);
        tree.layout(viewport);
        tree.layout(viewport);
        OreScrollPane scroll = find(tree.root(), OreScrollPane.class);
        assertNotNull(scroll);
        assertTrue(scroll.bounds().height() > 100f,
                "page-level scroll pane must grow past the fixed default height, got "
                        + scroll.bounds().height());
        assertTrue(scroll.bounds().height() >= tree.root().bounds().height() - 20f,
                "scroll pane should fill the page height");
        assertTrue(scroll.content().bounds().height() > scroll.bounds().height(),
                "content should overflow so the pane is scrollable");
    }

    private static void layout(ComponentTree tree) {
        tree.layout(VIEWPORT);
        tree.layout(VIEWPORT);
    }

    private static void click(ComponentTree tree, OreWidget widget) {
        Rect2f b = widget.bounds();
        float cx = b.x() + b.width() * 0.5f;
        float cy = b.y() + b.height() * 0.5f;
        tree.dispatch(pointer(IInputEvent.Kind.POINTER_DOWN, cx, cy));
        tree.dispatch(pointer(IInputEvent.Kind.POINTER_UP, cx, cy));
    }

    private static InputEvent pointer(IInputEvent.Kind kind, float x, float y) {
        return new InputEvent(kind, x, y, 0, 0, '\0');
    }

    private static <T extends OreWidget> T find(OreWidget root, Class<T> type) {
        if (type.isInstance(root)) {
            return type.cast(root);
        }
        for (OreWidget child : root.children()) {
            T match = find(child, type);
            if (match != null) {
                return match;
            }
        }
        return null;
    }
}