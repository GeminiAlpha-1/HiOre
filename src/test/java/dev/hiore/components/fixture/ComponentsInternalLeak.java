package dev.hiore.components.fixture;

import dev.hiore.components.internal.InternalLeakTarget;

/**
 * Negative fixture: code outside components.internal must not call it.
 */
public final class ComponentsInternalLeak {
    private ComponentsInternalLeak() {
    }

    public static Class<?> internalType() {
        return InternalLeakTarget.class;
    }
}