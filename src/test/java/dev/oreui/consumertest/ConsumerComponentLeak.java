package dev.oreui.consumertest;

import dev.oreui.components.OreButton;

/**
 * Negative fixture: consumer-test may only reach components through dev.oreui.components.scene.
 */
public final class ConsumerComponentLeak {
    private ConsumerComponentLeak() {
    }

    public static Class<?> componentType() {
        return OreButton.class;
    }
}