package dev.hiore.components;

import java.util.List;

public final class OreIcons {
    public static final IconKey CHECK = IconKey.of("hiore:check");
    public static final IconKey CHEVRON_DOWN = IconKey.of("hiore:chevron_down");
    public static final IconKey CLOSE = IconKey.of("hiore:close");
    public static final IconKey SEARCH = IconKey.of("hiore:search");
    public static final IconKey DOT = IconKey.of("hiore:dot");
    public static final IconKey PLUS = IconKey.of("hiore:plus");
    public static final IconKey MENU = IconKey.of("hiore:menu");

    private static final List<IconKey> ALL = List.of(CHECK, CHEVRON_DOWN, CLOSE, SEARCH, DOT, PLUS, MENU);

    private OreIcons() {
    }

    public static List<IconKey> all() {
        return ALL;
    }
}