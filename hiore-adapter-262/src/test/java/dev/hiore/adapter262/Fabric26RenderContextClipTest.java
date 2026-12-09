package dev.hiore.adapter262;

import dev.hiore.core.geom.Rect2f;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.joml.Matrix3x2f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * E2 clip fix: under FitPolicy.CONTAIN the viewport boundary must be inverse-transformed by the pose,
 * so base-canvas rects outside the raw logical size are not clipped to empty.
 */
class Fabric26RenderContextClipTest {
    private static final float VIEW_W = 480f;
    private static final float VIEW_H = 270f;
    private static final float SCENE_W = 800f;
    private static final float SCENE_H = 450f;
    private static final float MARGIN = 8f;

    /** pose = translate(offset) * scale(fit) with renderScale 1, mirroring SceneTickDriver.CONTAIN. */
    private static Matrix3x2f containPose() {
        float availW = Math.max(1f, VIEW_W - MARGIN * 2f);
        float availH = Math.max(1f, VIEW_H - MARGIN * 2f);
        float fit = Math.min(availW / SCENE_W, availH / SCENE_H);
        float offX = (VIEW_W - SCENE_W * fit) * 0.5f;
        float offY = (VIEW_H - SCENE_H * fit) * 0.5f;
        return new Matrix3x2f().translate(offX, offY).scale(fit);
    }

    @Test
    void containViewportClipCoversBaseCanvas() {
        Rect2f viewport = new Rect2f();
        Fabric26RenderContext.localViewport(containPose(), VIEW_W, VIEW_H, 1f, viewport);

        // The full base canvas must be inside the local viewport.
        assertTrue(viewport.x() <= 0f, "local viewport should extend to <=0: " + viewport);
        assertTrue(viewport.y() <= 0f, "local viewport should extend to <=0: " + viewport);
        assertTrue(viewport.right() >= SCENE_W, "local viewport should reach >=sceneW: " + viewport);
        assertTrue(viewport.bottom() >= SCENE_H, "local viewport should reach >=sceneH: " + viewport);
    }

    @Test
    void baseRectOutsideLogicalSizeIsNotClippedEmpty() {
        Rect2f viewport = new Rect2f();
        Fabric26RenderContext.localViewport(containPose(), VIEW_W, VIEW_H, 1f, viewport);

        Rect2f clip = new Rect2f(500f, 300f, 200f, 100f);
        boolean intersects = clip.intersect(viewport);

        assertTrue(intersects, "rect (500,300,200,100) must intersect the CONTAIN viewport");
        assertTrue(clip.width() > 0f && clip.height() > 0f,
                "rect must not collapse to empty under CONTAIN: " + clip);
    }

    @Test
    void identityPoseKeepsLogicalViewportUnchanged() {
        Rect2f viewport = new Rect2f();
        Fabric26RenderContext.localViewport(new Matrix3x2f(), VIEW_W, VIEW_H, 1f, viewport);
        assertEquals(0f, viewport.x(), 0.001f);
        assertEquals(0f, viewport.y(), 0.001f);
        assertEquals(VIEW_W, viewport.width(), 0.001f);
        assertEquals(VIEW_H, viewport.height(), 0.001f);
    }

    @Test
    void scissorUsesPoseToMapClipToScreen() {
        ScreenRectangle rect = Fabric26RenderContext.scissorOf(containPose(),
                new Rect2f(0f, 0f, SCENE_W, SCENE_H));
        assertTrue(rect.width() > 0 && rect.height() > 0);
        // The full base canvas maps to ~ the viewport interior (within the 8px fit margin).
        assertTrue(rect.left() >= 0 && rect.left() <= 32, "scissor left: " + rect.left());
        assertTrue(rect.top() >= 0 && rect.top() <= 32, "scissor top: " + rect.top());
    }
}