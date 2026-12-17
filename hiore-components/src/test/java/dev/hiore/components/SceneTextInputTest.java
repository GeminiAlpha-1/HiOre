package dev.hiore.components;

import dev.hiore.api.SceneSize;
import dev.hiore.components.platform.IInputEvent;
import dev.hiore.components.platform.ITextInputHost;
import dev.hiore.components.platform.InputEvent;
import dev.hiore.components.scene.SceneBuilder;
import dev.hiore.core.geom.Rect2f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SceneTextInputTest {
    private static final Rect2f VIEW = new Rect2f(0, 0, 400, 300);
    private static final InputEvent TAB = new InputEvent(IInputEvent.Kind.KEY_DOWN, 0, 0, KeyCodes.TAB, 0, 0);

    @Test
    void nativeCommitIsReadOnceAndFocusReturnsToHost() {
        NativeInput input = new NativeInput();
        var ctx = TestFixtures.context().setTextInputFactory(limit -> input);
        var scene = SceneBuilder.create(SceneSize.MEDIUM).textField("A").build().instantiate(ctx);
        var tree = scene.tree();
        tree.clearFocus();
        tree.layout(VIEW);
        assertNull(tree.focused());
        assertTrue(tree.dispatch(TAB));
        assertTrue(input.focus);
        assertFalse(tree.dispatch(new InputEvent(IInputEvent.Kind.CHAR_TYPED, 0, 0, 0, 0, '你')));
        input.text = "A你😀";
        tree.update(0);
        tree.update(0);
        OreTextField field = (OreTextField) tree.focused();
        assertEquals(input.text, field.text());
        assertEquals(input.text.length(), field.caret());
        assertFalse(tree.dispatch(new InputEvent(IInputEvent.Kind.POINTER_DOWN, -1, -1, 0, 0, 0)));
        tree.layout(VIEW);
        assertNull(tree.focused());
        assertFalse(input.focus);
    }

    @Test
    void numericValidationAndCaretStayLocal() {
        var scene = SceneBuilder.create(SceneSize.MEDIUM).textField(InputValidation.INT, 4, "12")
                .build().instantiate(TestFixtures.context().setTextInputFactory(limit -> {
                    throw new AssertionError("numeric field must retain validation");
                }));
        scene.layout(VIEW);
        var tree = scene.tree();
        assertFalse(tree.dispatch(new InputEvent(IInputEvent.Kind.CHAR_TYPED, 0, 0, 0, 0, 'a')));
        assertTrue(tree.dispatch(new InputEvent(IInputEvent.Kind.KEY_DOWN, 0, 0, KeyCodes.LEFT, 0, 0)));
        assertEquals(1, ((OreTextField) tree.focused()).caret());
    }

    private static final class NativeInput implements ITextInputHost {
        private String text;
        private boolean focus;

        public void setBounds(float x, float y, float width, float height) { }
        public void setValue(String value) { text = value; }
        public String value() { return text; }
        public void setMaxLength(int limit) { }
        public void setFocused(boolean focused) { focus = focused; }
        public boolean nativeFocused() { return focus; }
        public boolean keyPressed(int key, int modifiers) { throw new AssertionError(); }
        public boolean charTyped(int codepoint) { throw new AssertionError(); }
        public void insertText(String value) { throw new AssertionError(); }
        public int cursorPosition() { return text.length(); }
    }
}
