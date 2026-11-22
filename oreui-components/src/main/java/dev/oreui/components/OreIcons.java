package dev.oreui.components;

import java.util.List;

public final class OreIcons {
    public static final IconKey CHECK = IconKey.of("ore:check");
    public static final IconKey CHEVRON_DOWN = IconKey.of("ore:chevron_down");
    public static final IconKey CLOSE = IconKey.of("ore:close");
    public static final IconKey SEARCH = IconKey.of("ore:search");
    public static final IconKey DOT = IconKey.of("ore:dot");
    public static final IconKey PLUS = IconKey.of("ore:plus");

    private static final List<IconKey> ALL = List.of(CHECK, CHEVRON_DOWN, CLOSE, SEARCH, DOT, PLUS);

    private OreIcons() {
    }

    public static List<IconKey> all() {
        return ALL;
    }
}