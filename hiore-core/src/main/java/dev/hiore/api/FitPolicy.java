package dev.hiore.api;

/**
 * Controls how a scene's logical base canvas is mapped onto the current viewport (E2).
 */
public enum FitPolicy {
    /** Existing behaviour: render 1:1, centred, no scaling. */
    NONE,
    /** Uniformly scale the base canvas to fully fit the viewport, letter-boxed and centred. */
    CONTAIN
}