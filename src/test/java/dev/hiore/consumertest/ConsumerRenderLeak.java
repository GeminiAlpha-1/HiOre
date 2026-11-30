package dev.hiore.consumertest;

import dev.hiore.components.platform.IRenderContext;

/**
 * Negative fixture: consumer-test must never touch the render-submission contract.
 */
public final class ConsumerRenderLeak {
    private ConsumerRenderLeak() {
    }

    public static Class<?> renderContextType() {
        return IRenderContext.class;
    }
}