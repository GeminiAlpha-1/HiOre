package dev.oreui.components.layout;

import dev.oreui.components.IconKey;
import dev.oreui.components.LiteralText;
import dev.oreui.components.platform.IText;

import java.util.Objects;

/**
 * One top-nav entry: label, optional icon and action (P27). Typed record so callers cannot pass bare
 * strings/offsets.
 */
public record NavItem(IText label, IconKey icon, Runnable action) {
    public NavItem {
        Objects.requireNonNull(label, "label");
        action = action == null ? () -> {
        } : action;
    }

    public static NavItem of(String text, Runnable action) {
        return new NavItem(new LiteralText(text), null, action);
    }

    public static NavItem icon(String text, IconKey icon, Runnable action) {
        return new NavItem(new LiteralText(text), icon, action);
    }
}