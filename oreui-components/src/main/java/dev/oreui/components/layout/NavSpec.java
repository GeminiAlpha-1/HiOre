package dev.oreui.components.layout;

import dev.oreui.components.LiteralText;
import dev.oreui.components.OreWidget;
import dev.oreui.components.platform.IText;
import dev.oreui.theme.SizeToken;

import java.util.List;

/**
 * Top-nav specification: brand on the left, nav items in the middle, actions on the right, plus the
 * bar height as a token (P27).
 */
public record NavSpec(IText brand, List<NavItem> items, List<OreWidget> actions, SizeToken barHeight) {
    public NavSpec {
        items = items == null ? List.of() : List.copyOf(items);
        actions = actions == null ? List.of() : List.copyOf(actions);
        barHeight = barHeight == null ? SizeToken.CONTROL_HEIGHT_LG : barHeight;
    }

    public static NavSpec of(String brand, List<NavItem> items) {
        return new NavSpec(new LiteralText(brand), items, List.of(), SizeToken.CONTROL_HEIGHT_LG);
    }

    public static NavSpec of(String brand, List<NavItem> items, List<OreWidget> actions) {
        return new NavSpec(new LiteralText(brand), items, actions, SizeToken.CONTROL_HEIGHT_LG);
    }
}