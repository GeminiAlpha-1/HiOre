package dev.hiore.components;

/**
 * Interaction presets for {@link OreModelPreview}. The three modes are mutually exclusive so the
 * widget never holds contradictory interactive/auto-rotate flags.
 */
public enum ModelPreviewMode {
    /**
     * Left-button drag rotates yaw and pitch freely (pitch clamped); the wheel zooms.
     */
    FREE_ORBIT,
    /**
     * Constant-speed yaw rotation viewed from a raised three-quarter angle. Pointer input is not
     * consumed.
     */
    AUTO_ORBIT,
    /**
     * Frozen view: no dragging, no automatic rotation and no wheel zoom. The angle, zoom and
     * orthographic projection are set explicitly through the public setters.
     */
    FIXED
}