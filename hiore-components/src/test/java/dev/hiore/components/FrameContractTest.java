package dev.hiore.components;

import dev.hiore.api.SceneSize;
import dev.hiore.components.platform.IInputEvent;
import dev.hiore.components.platform.InputEvent;
import dev.hiore.components.scene.SceneBuilder;
import dev.hiore.core.geom.Rect2f;
import dev.hiore.theme.ControlState;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FrameContractTest {
    private final Rect2f viewport = new Rect2f(0, 0, 320, 240);
    private final TestRenderContext target = new TestRenderContext();

    @Test
    void stationaryPointerTracksMovedButtonBeforeExtraction() {
        var scene = SceneBuilder.create(SceneSize.MEDIUM).button("Go", true, null)
                .build().instantiate(TestFixtures.context());
        var tree = scene.tree();
        tree.clearFocus();
        var button = (OreButton) scene.root().children().getFirst();
        button.style().width(30);
        tree.layout(viewport);
        var move = new InputEvent(IInputEvent.Kind.POINTER_MOVE, button.bounds().x() + 40,
                button.bounds().y() + 2, 0, 0, 0);
        tree.dispatch(move);
        assertEquals(ControlState.DEFAULT, button.state());
        button.style().width(60);
        button.markDirty();
        tree.update(0);
        tree.layout(viewport);
        tree.dispatch(move);
        assertEquals(ControlState.HOVER, button.state());
        tree.renderBackground(target);
        tree.renderForeground(target);
        assertEquals(ControlState.HOVER, button.state());
        assertTrue(tree.failures().isEmpty());
    }

    @Test
    void steadyFormDoesNotAllocateOrMeasureDuringSubmission() {
        var scene = SceneBuilder.create(SceneSize.MEDIUM).label("HiOre").button("Click", true, null)
                .toggle(true).slider(0.4f).textField("abc").build().instantiate(TestFixtures.context());
        var tree = scene.tree();
        tree.clearFocus();
        for (int i = 0; i < 10000; i++) {
            frame(tree);
        }
        assertTrue(tree.failures().isEmpty());
        assertTrue(target.textCount() > 0);
        if (ManagementFactory.getThreadMXBean() instanceof com.sun.management.ThreadMXBean bean
                && bean.isThreadAllocatedMemoryEnabled()) {
            long best = Long.MAX_VALUE;
            for (int sample = 0; sample < 5; sample++) {
                long before = bean.getCurrentThreadAllocatedBytes();
                for (int i = 0; i < 1000; i++) {
                    frame(tree);
                }
                best = Math.min(best, bean.getCurrentThreadAllocatedBytes() - before);
            }
            System.out.println("P59 pure form bytes per 1000 frames = " + best);
            assertEquals(0, best);
        }
        assertTrue(tree.failures().isEmpty());
    }

    private void frame(ComponentTree tree) {
        tree.update(0.016f);
        tree.layout(viewport);
        tree.renderBackground(target);
        tree.renderForeground(target);
    }
}
