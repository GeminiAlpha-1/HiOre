package dev.hiore.adapter262;

import dev.hiore.core.geom.Rect2f;
import net.minecraft.client.gui.GuiGraphicsExtractor.ScissorStack;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.joml.Matrix3x2fc;

final class RenderStack {
    static final int MAX_DEPTH = 8;

    private final float[] opacityStack = new float[MAX_DEPTH];
    private int transformDepth;
    private int clipDepth;
    private int opacityDepth;
    private float opacity = 1f;

    void begin() {
        transformDepth = 1;
        clipDepth = 0;
        opacityDepth = 0;
        opacity = 1f;
    }

    void end(ScissorStack scissors) {
        while (clipDepth > 0) {
            popClip(scissors);
        }
        transformDepth = 0;
        clipDepth = 0;
        opacityDepth = 0;
        opacity = 1f;
    }

    int transformDepth() {
        return transformDepth;
    }

    int clipDepth() {
        return clipDepth;
    }

    float opacity() {
        return opacity;
    }

    void pushTransform() {
        transformDepth++;
    }

    void popTransform() {
        if (transformDepth <= 1) {
            throw new IllegalStateException("transform stack underflow");
        }
        transformDepth--;
    }

    void pushClip(ScissorStack scissors, Matrix3x2fc pose, Rect2f rect) {
        if (clipDepth >= MAX_DEPTH) {
            throw new IllegalStateException("clip stack overflow");
        }
        // Match GuiGraphicsExtractor.enableScissor. Vanilla intersects in screen space,
        // including any pre-existing host clip, even when the pose changes between levels.
        int x = Math.round(rect.x());
        int y = Math.round(rect.y());
        scissors.push(new ScreenRectangle(x, y, Math.round(rect.right()) - x,
                Math.round(rect.bottom()) - y).transformAxisAligned(pose));
        clipDepth++;
    }

    void popClip(ScissorStack scissors) {
        if (clipDepth <= 0) {
            throw new IllegalStateException("clip stack underflow");
        }
        scissors.pop();
        clipDepth--;
    }

    void pushOpacity(float alpha) {
        if (opacityDepth >= MAX_DEPTH) {
            throw new IllegalStateException("opacity stack overflow");
        }
        opacityStack[opacityDepth++] = opacity;
        opacity = Math.max(0f, Math.min(1f, opacity * alpha));
    }

    void popOpacity() {
        if (opacityDepth <= 0) {
            throw new IllegalStateException("opacity stack underflow");
        }
        opacity = opacityStack[--opacityDepth];
    }
}