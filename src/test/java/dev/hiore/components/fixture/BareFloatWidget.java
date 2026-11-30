package dev.hiore.components.fixture;

/**
 * Negative fixture: public widget constructors must not take bare float dimensions.
 */
public final class BareFloatWidget {
    public BareFloatWidget(float width, float height) {
        if (width < 0f || height < 0f) {
            throw new IllegalArgumentException("size");
        }
    }
}