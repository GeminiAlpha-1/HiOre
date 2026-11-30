package dev.hiore.components.internal;

/**
 * Negative fixture target: lives in the internal package so boundary rules can be proven to reject
 * references from outside. Production code must not contain classes in this package.
 */
public final class InternalLeakTarget {
    public static final String NAME = "internal-leak-target";

    private InternalLeakTarget() {
    }
}