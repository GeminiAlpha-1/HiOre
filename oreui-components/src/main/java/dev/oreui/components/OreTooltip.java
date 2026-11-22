package dev.oreui.components;

import dev.oreui.components.platform.IRenderContext;
import dev.oreui.components.platform.IText;
import dev.oreui.components.platform.TextMetrics;
import dev.oreui.core.geom.Rect2f;
import dev.oreui.layout.ViewportClamp;
import dev.oreui.theme.SizeToken;
import dev.oreui.theme.Border;
import dev.oreui.theme.ColorRole;
import dev.oreui.theme.Space;
import dev.oreui.theme.TypeRole;

public final class OreTooltip extends OreWidget {
    private final IText text;
    private final TooltipPlacement placement;
    private final Rect2f popup = new Rect2f();
    private boolean shown = true;

    public OreTooltip(ComponentContext context, IText text, TooltipPlacement placement) {
        super(context);
        this.text = text;
        this.placement = placement;
        style().width(SizeToken.SLIDER_WIDTH.value()).height(SizeToken.SLOT_LARGE.value());
    }

    public void setShown(boolean shown) {
        this.shown = shown;
    }

    public void place(Rect2f anchor, Rect2f viewport) {
        float x;
        float y;
        switch (placement) {
            case TOP -> {
                x = anchor.x();
                y = anchor.y() - bounds().height() - Space.XS.value();
            }
            case RIGHT -> {
                x = anchor.right() + Space.XS.value();
                y = anchor.y();
            }
            case AUTO_CURSOR -> {
                x = anchor.x() + Space.SM.value();
                y = anchor.y() + Space.SM.value();
            }
            default -> {
                x = anchor.x();
                y = anchor.bottom() + Space.XS.value();
            }
        }
        popup.set(x, y, bounds().width(), bounds().height());
        ViewportClamp.clampPopup(popup, viewport);
    }

    public Rect2f popup() {
        return popup;
    }

    private Rect2f area() {
        return popup.width() > 0f ? popup : bounds();
    }

    @Override
    public void renderBackground(IRenderContext ctx) {
        if (!shown) {
            return;
        }
        Rect2f area = area();
        fill(ctx, ColorRole.TOOLTIP_BG, area.x(), area.y(), area.width(), area.height());
        outline(ctx, ColorRole.BORDER_OUTER, area.x(), area.y(), area.width(), area.height(), Border.HAIRLINE.value());
        outline(ctx, ColorRole.TOOLTIP_BORDER, area.x() + Border.HAIRLINE.value(), area.y() + Border.HAIRLINE.value(),
                area.width() - Border.THICK.value(), area.height() - Border.THICK.value(), Border.HAIRLINE.value());
    }

    @Override
    public void renderForeground(IRenderContext ctx) {
        if (!shown) {
            return;
        }
        Rect2f area = area();
        TextMetrics metrics = context.textMeasurer().measure(text, TypeRole.CAPTION, 0f);
        text(ctx, text, area.x() + (Space.XS.value() + Space.XXS.value()),
                textCenterY(area.y() + Border.THICK.value(), Math.max(Border.HAIRLINE.value(), area.height() - Space.XS.value()), metrics),
                TypeRole.CAPTION, ColorRole.TEXT_PRIMARY);
    }

    public TooltipPlacement placement() {
        return placement;
    }
}