package dev.hiore.adapter262;

import dev.hiore.core.geom.Rect2f;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * E2: PIP/model rect mapping uses {@code offset + rect * fitScale}; identity returns the source rect
 * so {@code submitItem} (which relies on the pose) is never double-scaled here.
 */
class Fabric26GameObjectRendererFitTest {
    @Test
    void entityFitsBothAxesAndCapsSmallModels() {
        assertEquals(19f, Fabric26GameObjectRenderer.entityScale(38, 38, 0.6f, 1.8f), 0.001f);
        assertEquals(9f, Fabric26GameObjectRenderer.entityScale(20, 40, 2, 1), 0.001f);
        assertEquals(30f, Fabric26GameObjectRenderer.entityScale(38, 38, 0, 0));
    }

    @Test
    void unboundRendererSkipsNativeAndPlaceholderHandles() {
        var renderer = new Fabric26GameObjectRenderer();
        Rect2f rect = new Rect2f(0, 0, 38, 38);
        renderer.submitEntity(new Fabric26EntityHandle(null), rect, 0, 0);
        renderer.submitItem(dev.hiore.components.scene.SceneItems.item(5), rect, 1);
        renderer.submitFluid(dev.hiore.components.scene.SceneItems.fluid(), rect);
    }

    @Test
    void failedItemSubmissionRestoresHostPoseAndDepth() {
        Matrix3x2fStack pose = new Matrix3x2fStack(3);
        pose.pushMatrix();
        pose.translate(20f, 30f).scale(2f);
        Matrix3x2f host = new Matrix3x2f(pose);
        Rect2f rect = new Rect2f(10f, 20f, 16f, 16f);
        // A missing extractor fails at item submission, after both transforms.
        assertThrows(NullPointerException.class,
                () -> Fabric26GameObjectRenderer.drawItem(pose, rect, 0.5f, null, null));
        assertEquals(host, new Matrix3x2f(pose));
        pose.popMatrix();
        assertEquals(new Matrix3x2f(), new Matrix3x2f(pose));
    }

    @Test
    void identityReturnsSameRect() {
        Rect2f rect = new Rect2f(10f, 20f, 30f, 40f);
        Rect2f out = new Rect2f();
        assertSame(rect, Fabric26GameObjectRenderer.mapFit(rect, 0f, 0f, 1f, out));
    }

    @Test
    void mapsOffsetAndScale() {
        Rect2f rect = new Rect2f(10f, 20f, 30f, 40f);
        Rect2f out = new Rect2f();
        Rect2f mapped = Fabric26GameObjectRenderer.mapFit(rect, 100f, 200f, 2f, out);

        assertSame(out, mapped);
        assertEquals(120f, mapped.x(), 0.001f);
        assertEquals(240f, mapped.y(), 0.001f);
        assertEquals(60f, mapped.width(), 0.001f);
        assertEquals(80f, mapped.height(), 0.001f);
    }
}