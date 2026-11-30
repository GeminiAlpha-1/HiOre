package dev.hiore.components.platform;

import dev.hiore.core.geom.Rect2f;

public interface IGameObjectRenderer {
    void submitItem(IItemHandle handle, Rect2f rect, float scale);

    void submitFluid(IFluidHandle handle, Rect2f rect);

    void submitEntity(IEntityHandle handle, Rect2f rect, float yaw, float pitch);

    /**
     * Submits a model preview. The default is a no-op so an adapter that does not support model
     * previews keeps compiling; {@link dev.hiore.components.OreModelPreview} then shows its
     * placeholder instead of failing.
     */
    default void submitModel(IModelPreviewHandle handle, Rect2f rect, float yaw, float pitch,
                             float zoom, boolean orthographic) {
    }

    interface IItemHandle {
        boolean isEmpty();

        int count();

        boolean isDamageable();

        int durability();

        int durabilityMax();
    }

    interface IFluidHandle {
    }

    interface IEntityHandle {
    }
}