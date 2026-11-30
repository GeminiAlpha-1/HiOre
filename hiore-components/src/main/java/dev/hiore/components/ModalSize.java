package dev.hiore.components;

import dev.hiore.theme.SizeToken;

public enum ModalSize {
    CONFIRM_SM(SizeToken.MODAL_W_SM, 100f),
    DIALOG_MD(SizeToken.MODAL_W_MD, SizeToken.TAB_STRIP_WIDTH.value()),
    FULLSCREEN(null, 0f);

    private final SizeToken width;
    private final float height;

    ModalSize(SizeToken width, float height) {
        this.width = width;
        this.height = height;
    }

    public boolean fullscreen() {
        return this == FULLSCREEN;
    }

    public int width() {
        return width == null ? 0 : width.value();
    }

    public float height() {
        return height;
    }
}