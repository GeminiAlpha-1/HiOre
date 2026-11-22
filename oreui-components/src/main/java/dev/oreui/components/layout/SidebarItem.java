package dev.oreui.components.layout;

import dev.oreui.components.IconKey;
import dev.oreui.components.LiteralText;
import dev.oreui.components.platform.IText;

import java.util.Objects;

/**
 * One sidebar entry (flat level only in the first phase, P27).
 */
public record SidebarItem(IText label, IconKey icon, Runnable action) {
    public SidebarItem {
        Objects.requireNonNull(label, "label");
        action = action == null ? () -> {
        } : action;
    }

    public static SidebarItem of(String text, Runnable action) {
        return new SidebarItem(new LiteralText(text), null, action);
    }

    public static SidebarItem icon(String text, IconKey icon, Runnable action) {
        return new SidebarItem(new LiteralText(text), icon, action);
    }
}