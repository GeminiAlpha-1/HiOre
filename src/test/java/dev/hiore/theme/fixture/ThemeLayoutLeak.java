package dev.hiore.theme.fixture;

import dev.hiore.layout.LayoutModule;

/**
 * Negative fixture: theme must not depend on layout.
 */
public final class ThemeLayoutLeak {
    private ThemeLayoutLeak() {
    }

    public static Class<?> layoutType() {
        return LayoutModule.class;
    }
}