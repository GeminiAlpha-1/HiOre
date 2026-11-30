package dev.hiore.components.render;

/**
 * Escape hatch for business-side drawing (charts, previews, decorations). Implementations receive
 * only {@link CustomRenderContext}; direct {@code IRenderContext} submission stays forbidden.
 */
@FunctionalInterface
public interface OreCustomRender {
    void render(CustomRenderContext context);
}