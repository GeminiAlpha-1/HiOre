package dev.oreui.components.layout;

import dev.oreui.components.LiteralText;
import dev.oreui.components.OreWidget;
import dev.oreui.components.platform.IText;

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