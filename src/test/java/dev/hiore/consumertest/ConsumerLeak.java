package dev.hiore.consumertest;

import dev.hiore.layout.LayoutModule;

/**
 * Negative fixture: consumer-test must only touch dev.hiore.api.
 */
public final class ConsumerLeak {
    private ConsumerLeak() {
    }

    public static Class<?> nonApiType() {
        return LayoutModule.class;
    }
}