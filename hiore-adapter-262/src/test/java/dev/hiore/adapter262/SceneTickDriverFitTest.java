package dev.hiore.adapter262;

import dev.hiore.api.FitPolicy;
import dev.hiore.core.geom.Rect2f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** E2: fit transform math and input round-trip for {@link SceneTickDriver}. */
class SceneTickDriverFitTest {
    private static final float EPS = 0.01f;

    private static final class Capture {
        private float x;
        private float y;
        private float w;
        private float h;

        private void store(Rect2f vp) {
            x = vp.x();
            y = vp.y();
            w = vp.width();
            h = vp.height();
        }
    }

    private static SceneTickDriver driver(FitPolicy policy, float min, float max, float margin,
                                          Capture capture) {
        return new SceneTickDriver(() -> 0.016f, capture::store, delta -> {
        }, policy, min, max, margin);
    }

    @Test
    void noneKeepsLegacyCentering() {
        Capture c = new Capture();
        SceneTickDriver d = driver(FitPolicy.NONE, 0.25f, 1f, 8f, c);
        d.tick(1920f, 1080f, 800f, 450f);

        assertEquals(560f, d.offsetX(), EPS);
        assertEquals(315f, d.offsetY(), EPS);
        assertEquals(1f, d.scale(), EPS);
        assertEquals(560f, c.x, EPS);
        assertEquals(315f, c.y, EPS);
        assertEquals(800f, c.w, EPS);
        assertEquals(450f, c.h, EPS);
    }

    @Test
    void containWideClampsToMaxScaleAndLaysOutAtLogicalSize() {
        Capture c = new Capture();
        SceneTickDriver d = driver(FitPolicy.CONTAIN, 0.25f, 1f, 8f, c);
        d.tick(1920f, 1080f, 800f, 450f);

        assertEquals(1f, d.scale(), EPS);
        assertEquals(560f, d.offsetX(), EPS);
        assertEquals(315f, d.offsetY(), EPS);
        // Layout viewport is always the unscaled base canvas.
        assertEquals(0f, c.x, EPS);
        assertEquals(0f, c.y, EPS);
        assertEquals(800f, c.w, EPS);
        assertEquals(450f, c.h, EPS);
    }

    @Test
    void containSmallViewportScalesDown() {
        Capture c = new Capture();
        SceneTickDriver d = driver(FitPolicy.CONTAIN, 0.25f, 1f, 8f, c);
        d.tick(640f, 360f, 800f, 450f);

        assertEquals(344f / 450f, d.scale(), EPS);
        assertEquals(14.2222f, d.offsetX(), EPS);
        assertEquals(8f, d.offsetY(), EPS);
    }

    @Test
    void containPortraitScalesByWidth() {
        Capture c = new Capture();
        SceneTickDriver d = driver(FitPolicy.CONTAIN, 0.25f, 1f, 8f, c);
        d.tick(400f, 700f, 800f, 450f);

        assertEquals(0.48f, d.scale(), EPS);
        assertEquals(8f, d.offsetX(), EPS);
        assertEquals(242f, d.offsetY(), EPS);
    }

    @Test
    void containHonoursMinScale() {
        Capture c = new Capture();
        SceneTickDriver d = driver(FitPolicy.CONTAIN, 0.25f, 1f, 8f, c);
        d.tick(640f, 360f, 4000f, 4000f);

        assertEquals(0.25f, d.scale(), EPS);
    }

    @Test
    void inputInverseRoundTripRecoversScenePoint() {
        Capture c = new Capture();
        SceneTickDriver d = driver(FitPolicy.CONTAIN, 0.25f, 1f, 8f, c);
        d.tick(640f, 360f, 800f, 450f);

        float sceneX = 300f;
        float sceneY = 200f;
        float screenX = d.offsetX() + sceneX * d.scale();
        float screenY = d.offsetY() + sceneY * d.scale();

        float backX = (screenX - d.offsetX()) / d.scale();
        float backY = (screenY - d.offsetY()) / d.scale();

        assertEquals(sceneX, backX, EPS);
        assertEquals(sceneY, backY, EPS);
    }
}