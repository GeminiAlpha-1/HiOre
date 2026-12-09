package dev.hiore.adapter262;

import dev.hiore.core.geom.Rect2f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * E2: PIP/model rect mapping uses {@code offset + rect * fitScale}; identity returns the source rect
 * so {@code submitItem} (which relies on the pose) is never double-scaled here.
 */
class Fabric26GameObjectRendererFitTest {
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