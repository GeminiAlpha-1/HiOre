package dev.hiore.components.layout;

import dev.hiore.components.LiteralText;
import dev.hiore.components.OreWidget;
import dev.hiore.components.platform.IText;

import java.util.Objects;

/**
 * One vertical section of a single-page layout (P27).
 */
public record Section(IText title, OreWidget content) {
    public Section {
        Objects.requireNonNull(title, "title");
    }

    public static Section of(String title, OreWidget content) {
        return new Section(new LiteralText(title), content);
    }
}