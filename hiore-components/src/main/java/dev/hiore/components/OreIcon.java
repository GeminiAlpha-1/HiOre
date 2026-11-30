package dev.hiore.components;

import dev.hiore.components.platform.IRenderContext;
import dev.hiore.theme.ColorRole;
import dev.hiore.theme.SizeToken;

import java.util.Objects;

public final class OreIcon extends OreWidget {
    private final IconKey key;
    private final int size;
    private final ColorRole color;

    public OreIcon(ComponentContext context, IconKey key, int size) {
        this(context, key, size, ColorRole.ICON_PRIMARY);
    }

    public OreIcon(ComponentContext context, IconKey key, SizeToken size) {
        this(context, key, size.value(), ColorRole.ICON_PRIMARY);
    }

    public OreIcon(ComponentContext context, IconKey key, int size, ColorRole color) {
        super(context);
        this.key = Objects.requireNonNull(key, "key");
        this.size = size;
        this.color = Objects.requireNonNull(color, "color");
        style().width(size).height(size);
    }

    public IconKey key() {
        return key;
    }

    public int size() {
        return size;
    }

    @Override
    public void renderBackground(IRenderContext ctx) {
        icon(ctx, key, bounds().x(), bounds().y(), size, color);
    }
}