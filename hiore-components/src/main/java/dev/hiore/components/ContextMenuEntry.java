package dev.hiore.components;

import dev.hiore.components.platform.IText;

public record ContextMenuEntry(IText label, boolean danger, Runnable action) {
    public ContextMenuEntry {
        action = action == null ? () -> {
        } : action;
    }
}