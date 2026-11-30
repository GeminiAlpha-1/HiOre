package dev.hiore.components;

import dev.hiore.components.platform.IRenderContext;
import dev.hiore.theme.Border;
import dev.hiore.theme.ColorRole;
import dev.hiore.theme.SizeToken;

public final class OreDivider extends OreWidget {
    private final Orientation orientation;

    public OreDivider(ComponentContext context, Orientation orientation) {
        super(context);
        this.orientation = orientation;
        if (orientation == Orientation.HORIZONTAL) {
            style().height(SizeToken.DIVIDER.value());
        } else {
            style().width(SizeToken.DIVIDER.value());
        }
    }

    @Override
    public void renderBackground(IRenderContext ctx) {
        float x = bounds().x();
        float y = bounds().y();
        float hairline = Border.HAIRLINE.value();
        if (orientation == Orientation.HORIZONTAL) {
            fill(ctx, ColorRole.DIVIDER_DARK, x, y, bounds().width(), hairline);
            fill(ctx, ColorRole.DIVIDER_LIGHT, x, y + hairline, bounds().width(), hairline);
        } else {
            fill(ctx, ColorRole.DIVIDER_DARK, x, y, hairline, bounds().height());
            fill(ctx, ColorRole.DIVIDER_LIGHT, x + hairline, y, hairline, bounds().height());
        }
    }
}