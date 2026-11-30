package dev.hiore.adapter262.fixture;

import dev.hiore.components.internal.InternalLeakTarget;

/**
 * Negative fixture: adapter262 must not call components.internal directly.
 */
public final class AdapterInternalLeak {
    private AdapterInternalLeak() {
    }

    public static Class<?> internalType() {
        return InternalLeakTarget.class;
    }
}