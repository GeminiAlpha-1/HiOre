package dev.hiore.components.scene;

import dev.hiore.components.platform.IGameObjectRenderer.IFluidHandle;
import dev.hiore.components.platform.IGameObjectRenderer.IItemHandle;

/**
 * Plain-data game-object handles for scenes that only need counts/levels (no real ItemStack).
 * Adapters replace them with native handles when real items are available.
 */
public final class SceneItems {
    private SceneItems() {
    }

    public static IItemHandle item(int count) {
        return new PlainItem(count, false, 0, 0);
    }

    public static IItemHandle item(int count, boolean damageable, int durability, int durabilityMax) {
        return new PlainItem(count, damageable, durability, durabilityMax);
    }

    public static IFluidHandle fluid() {
        return new PlainFluid();
    }

    private record PlainItem(int count, boolean damageable, int durability, int durabilityMax)
            implements IItemHandle {
        @Override
        public boolean isEmpty() {
            return count <= 0;
        }

        @Override
        public int count() {
            return count;
        }

        @Override
        public boolean isDamageable() {
            return damageable;
        }

        @Override
        public int durability() {
            return durability;
        }

        @Override
        public int durabilityMax() {
            return durabilityMax;
        }
    }

    private static final class PlainFluid implements IFluidHandle {
    }
}