package dev.hiore.adapter262;

import dev.hiore.components.platform.ITimeSource;
import dev.hiore.core.geom.Rect2f;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HiOreHostTimeSourceTest {
    @Test
    void sameFrameHitUsesUpdatedBoundsAndResizeDoesNotAdvanceTime() {
        Rect2f hit = new Rect2f();
        int[] updates = {0};
        SceneTickDriver driver = new SceneTickDriver(() -> 1f,
                viewport -> hit.set(viewport.x(), viewport.y(), updates[0] * 10f, 10f),
                delta -> updates[0]++);
        driver.layout(100, 80, 40, 20);
        assertEquals(0, updates[0]);
        driver.tick(100, 80, 40, 20);
        assertEquals(true, hit.contains(35, 35));
        driver.layout(120, 80, 40, 20);
        assertEquals(1, updates[0]);
        assertEquals(true, hit.contains(45, 35));
    }

    @Test
    void forwardsDeltaUnchangedAndCentresViewport() {
        List<Float> deltas = new ArrayList<>();
        List<Rect2f> layouts = new ArrayList<>();
        ITimeSource time = () -> 0.25f;
        SceneTickDriver driver = new SceneTickDriver(time, layouts::add, deltas::add);

        driver.tick(100f, 80f, 40f, 20f);

        assertEquals(List.of(0.25f), deltas);
        assertEquals(1, layouts.size());
        Rect2f viewport = layouts.get(0);
        assertEquals(30f, viewport.x(), 1e-6f);
        assertEquals(30f, viewport.y(), 1e-6f);
        assertEquals(40f, viewport.width(), 1e-6f);
        assertEquals(20f, viewport.height(), 1e-6f);
    }

    @Test
    void virtualDurationIsStableAcrossFrameRates() {
        assertVirtualDuration(20, 1f / 20f);
        assertVirtualDuration(60, 1f / 60f);
        assertVirtualDuration(144, 1f / 144f);
    }

    private static void assertVirtualDuration(int framesPerSecond, float frameDelta) {
        List<Float> deltas = new ArrayList<>();
        SceneTickDriver driver = new SceneTickDriver(() -> frameDelta, viewport -> { }, deltas::add);
        for (int frame = 0; frame < framesPerSecond; frame++) {
            driver.tick(100f, 80f, 40f, 20f);
        }

        float total = 0f;
        for (float delta : deltas) {
            total += delta;
        }
        assertEquals(framesPerSecond, deltas.size());
        assertEquals(1f, total, 1e-5f);
    }
}