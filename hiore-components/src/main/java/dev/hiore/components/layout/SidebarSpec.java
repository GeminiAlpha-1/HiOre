package dev.hiore.components.layout;

import dev.hiore.components.LiteralText;
import dev.hiore.components.SurfaceVariant;
import dev.hiore.components.platform.IText;
import dev.hiore.theme.SizeToken;
import dev.hiore.theme.Space;

import java.util.List;

/**
 * Sidebar specification: width and content surface are tokens; hierarchy is intentionally out of
 * scope for the first phase (P27).
 */
public record SidebarSpec(IText title, List<SidebarItem> items, SizeToken width,
                          SurfaceVariant contentVariant, Space contentPadding) {
    public SidebarSpec {
        items = items == null ? List.of() : List.copyOf(items);
        width = width == null ? SizeToken.TAB_STRIP_WIDTH : width;
        contentVariant = contentVariant == null ? SurfaceVariant.CARD : contentVariant;
        contentPadding = contentPadding == null ? Space.SM : contentPadding;
    }

    public static SidebarSpec of(String title, List<SidebarItem> items) {
        return new SidebarSpec(new LiteralText(title), items, SizeToken.TAB_STRIP_WIDTH,
                SurfaceVariant.CARD, Space.SM);
    }
}