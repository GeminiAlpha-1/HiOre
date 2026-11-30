package dev.hiore.adapter262;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Public accessor for the {@link GuiRenderState} behind a {@link GuiGraphicsExtractor}. 26.2 keeps
 * the field private; custom PIP renderers in a consumer adapter need the state object to enqueue
 * their pictures. Reflection stays confined to this adapter class.
 */
public final class OreGuiRenderState {
    private static final Logger LOG = LoggerFactory.getLogger("hiore-adapter");
    private static final Field FIELD = guiStateField();
    private static final AtomicBoolean LOGGED = new AtomicBoolean();

    private OreGuiRenderState() {
    }

    /**
     * @return the render state, or {@code null} when the field is unavailable on this runtime
     */
    public static GuiRenderState state(GuiGraphicsExtractor extractor) {
        if (FIELD == null || extractor == null) {
            return null;
        }
        try {
            return (GuiRenderState) FIELD.get(extractor);
        } catch (IllegalAccessException exception) {
            if (LOGGED.compareAndSet(false, true)) {
                LOG.error("[hiore] cannot access GuiRenderState", exception);
            }
            return null;
        }
    }

    /**
     * Enqueues a custom PIP state in the current GUI render pass. No-op when the state is
     * unavailable, so a failed accessor degrades to an empty preview instead of breaking the frame.
     */
    public static void addPictureInPicture(GuiGraphicsExtractor extractor,
                                           PictureInPictureRenderState state) {
        GuiRenderState renderState = state(extractor);
        if (renderState != null && state != null) {
            renderState.addPicturesInPictureState(state);
        }
    }

    private static Field guiStateField() {
        try {
            Field field = GuiGraphicsExtractor.class.getDeclaredField("guiRenderState");
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException exception) {
            LOG.error("[hiore] cannot access GuiRenderState", exception);
            return null;
        }
    }
}