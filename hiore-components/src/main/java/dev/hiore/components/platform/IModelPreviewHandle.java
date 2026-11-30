package dev.hiore.components.platform;

/**
 * Opaque handle for a model preview. The component layer only needs a stable cache key and a
 * readiness flag; parsing, textures and native model types stay in the platform adapter.
 */
public interface IModelPreviewHandle {
    /**
     * Stable cache key. It must not contain user-supplied paths.
     */
    String key();

    /**
     * {@code true} when the model has been parsed and its textures are available. A false value
     * makes the preview draw its placeholder instead of asking the platform to render.
     */
    boolean isReady();
}