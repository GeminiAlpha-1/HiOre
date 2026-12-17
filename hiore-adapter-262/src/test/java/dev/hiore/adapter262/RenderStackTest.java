package dev.hiore.adapter262;

import dev.hiore.core.geom.Rect2f;
import org.joml.Matrix3x2f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RenderStackTest {
    @Test
    void beginEndResetsAllDepths() throws ReflectiveOperationException {
        var host = Fabric26RenderContextClipTest.host();
        RenderStack stack = new RenderStack();
        stack.begin();
        assertEquals(1, stack.transformDepth());
        assertEquals(0, stack.clipDepth());
        assertEquals(1f, stack.opacity());
        stack.pushTransform();
        stack.pushClip(host, new Matrix3x2f(), new Rect2f());
        stack.pushOpacity(0.5f);
        stack.end(host);
        assertEquals(0, stack.transformDepth());
        assertEquals(0, stack.clipDepth());
        assertEquals(1f, stack.opacity());
        stack.end(host);
        assertEquals(0, stack.transformDepth());
    }

    @Test
    void transformUnderflowIsRejected() {
        RenderStack stack = new RenderStack();
        stack.begin();
        assertThrows(IllegalStateException.class, stack::popTransform);
        stack.pushTransform();
        stack.popTransform();
        assertEquals(1, stack.transformDepth());
    }

    @Test
    void clipOverflowAndUnderflowAreRejected() throws ReflectiveOperationException {
        var host = Fabric26RenderContextClipTest.host();
        RenderStack stack = new RenderStack();
        stack.begin();
        assertThrows(IllegalStateException.class, () -> stack.popClip(host));
        for (int i = 0; i < RenderStack.MAX_DEPTH; i++) {
            stack.pushClip(host, new Matrix3x2f(), new Rect2f());
        }
        assertThrows(IllegalStateException.class, () -> stack.pushClip(host, new Matrix3x2f(), new Rect2f()));
        for (int i = 0; i < RenderStack.MAX_DEPTH; i++) {
            stack.popClip(host);
        }
        assertEquals(0, stack.clipDepth());
    }

    @Test
    void opacityMultipliesClampsAndRestores() {
        RenderStack stack = new RenderStack();
        stack.begin();
        stack.pushOpacity(0.5f);
        assertEquals(0.5f, stack.opacity());
        stack.pushOpacity(0f);
        assertEquals(0f, stack.opacity());
        stack.popOpacity();
        assertEquals(0.5f, stack.opacity());
        stack.popOpacity();
        assertEquals(1f, stack.opacity());
    }

    @Test
    void opacityStackBoundariesAreRejected() {
        RenderStack stack = new RenderStack();
        stack.begin();
        assertThrows(IllegalStateException.class, stack::popOpacity);
        for (int i = 0; i < RenderStack.MAX_DEPTH; i++) {
            stack.pushOpacity(0.5f);
        }
        assertThrows(IllegalStateException.class, () -> stack.pushOpacity(0.5f));
    }
}