package dev.hiore.consumertest;

import dev.hiore.components.OreButton;

/**
 * Negative fixture: consumer-test may only reach components through dev.hiore.components.scene.
 */
public final class ConsumerComponentLeak {
    private ConsumerComponentLeak() {
    }

    public static Class<?> componentType() {
        return OreButton.class;
    }
}