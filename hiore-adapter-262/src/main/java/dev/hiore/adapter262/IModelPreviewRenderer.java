package dev.hiore.adapter262;

import dev.hiore.components.platform.IModelPreviewHandle;
import dev.hiore.core.geom.Rect2f;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Platform-side hook for custom model rendering. Implementations live in the consuming mod's
 * adapter: they parse their model format, build textures and submit the PIP state. HiOre itself
 * never parses a model format or holds a native model type.
 */
public interface IModelPreviewRenderer {
    /**
     * @param rect       absolute GUI-space rectangle allocated to the preview
     * @param yaw        yaw in degrees
     * @param pitch      pitch in degrees (positive looks down from above)
     * @param zoom       scale clamped by the widget to 0.5..2.0
     * @param orthographic whether the caller requested an orthographic projection
     * @param partialTick current frame interpolation for animation sampling
     */
    void submit(IModelPreviewHandle handle, GuiGraphicsExtractor extractor, Rect2f rect,
                float yaw, float pitch, float zoom, boolean orthographic, float partialTick);
}