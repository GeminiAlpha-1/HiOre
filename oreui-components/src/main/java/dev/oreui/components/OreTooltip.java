package dev.oreui.components;

import dev.oreui.components.platform.IRenderContext;
import dev.oreui.components.platform.IText;
import dev.oreui.components.platform.TextMetrics;
import dev.oreui.core.geom.Rect2f;
import dev.oreui.layout.ViewportClamp;
import dev.oreui.theme.Border;
import dev.oreui.theme.ColorRole;
import dev.oreui.theme.Motion;
import dev.oreui.theme.SizeToken;
import dev.oreui.theme.Space;
import dev.oreui.theme.TypeRole;

import java.util.List;

public final class OreTooltip extends OreWidget {
    private static final float MAX_WIDTH = SizeToken.TOOLTIP_MAX_WIDTH.value();
    private static final float PADDING = Space.XS.value() + Space.XXS.value();
    private static final float MIN_HEIGHT = SizeToken.SLOT_LARGE.value();
    private static final float FADE_IN_SECONDS = Motion.TOOLTIP_DELAY.millis() / 1000f;
    private static final float FADE_OUT_SECONDS = Motion.FAST.millis() / 1000f;

    private final IText text;
    private final TooltipPlacement placement;
    private final Rect2f popup = new Rect2f();
    private List<String> lines = List.of();
    private int inkTop;
    private int inkHeight;
    private boolean shown = true;
    private float visibleAge;
    private float hiddenAge;

    public OreTooltip(ComponentContext context, IText text, TooltipPlacement placement) {
        super(context);
        this.text = text;
        this.placement = placement;
        refresh();
    }

    public void setShown(boolean shown) {
        if (this.shown == shown) {
            return;
        }
        this.shown = shown;
        if (shown) {
            visibleAge = 0f;
        } else {
            hiddenAge = 0f;
        }
    }

    public List<String> lines() {
        return lines;
    }

    @Override
    public void update(float deltaSeconds) {
        if (shown) {
            visibleAge += deltaSeconds;
        } else {
            hiddenAge += deltaSeconds;
        }
        super.update(deltaSeconds);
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

    private void refresh() {
        TextMetrics metrics = context.textMeasurer().measure(text, TypeRole.CAPTION, MAX_WIDTH);
        inkTop = metrics.inkTop();
        inkHeight = metrics.inkHeight();
        List<String> measured = metrics.lines();
        lines = measured.isEmpty() ? List.of("") : List.copyOf(measured);
        float lineHeight = context.theme().type(TypeRole.CAPTION).lineHeight();
        float maxLineWidth = 0f;
        for (String line : lines) {
            maxLineWidth = Math.max(maxLineWidth,
                    context.textMeasurer().measure(new LiteralText(line), TypeRole.CAPTION, 0f).width());
        }
        float width = Math.min(MAX_WIDTH, maxLineWidth + PADDING * 2f);
        float height = Math.max(MIN_HEIGHT, lines.size() * lineHeight + PADDING * 2f);
        style().width(width).height(height);
    }

    private float alpha() {
        if (shown) {
            return visibleAge >= FADE_IN_SECONDS ? 1f : 0f;
        }
        if (hiddenAge <= 0f) {
            return 0f;
        }
        return Math.max(0f, 1f - hiddenAge / FADE_OUT_SECONDS);
    }

    private Rect2f area() {
        return popup.width() > 0f ? popup : bounds();
    }

    @Override
    public void renderBackground(IRenderContext ctx) {
        float alpha = alpha();
        if (alpha <= 0f) {
            return;
        }
        Rect2f area = area();
        ctx.pushOpacity(alpha);
        try {
            fill(ctx, ColorRole.TOOLTIP_BG, area.x(), area.y(), area.width(), area.height());
            outline(ctx, ColorRole.BORDER_OUTER, area.x(), area.y(), area.width(), area.height(), Border.HAIRLINE.value());
            outline(ctx, ColorRole.TOOLTIP_BORDER, area.x() + Border.HAIRLINE.value(), area.y() + Border.HAIRLINE.value(),
                    area.width() - Border.THICK.value(), area.height() - Border.THICK.value(), Border.HAIRLINE.value());
        } finally {
            ctx.popOpacity();
        }
    }

    @Override
    public void renderForeground(IRenderContext ctx) {
        float alpha = alpha();
        if (alpha <= 0f) {
            return;
        }
        Rect2f area = area();
        float lineHeight = context.theme().type(TypeRole.CAPTION).lineHeight();
        float inkOffset = inkHeight > 0
                ? Math.round((lineHeight - inkHeight) * 0.5f) - inkTop : 0f;
        ctx.pushOpacity(alpha);
        try {
            for (int i = 0; i < lines.size(); i++) {
                text(ctx, new LiteralText(lines.get(i)),
                        area.x() + PADDING,
                        area.y() + PADDING + i * lineHeight + inkOffset,
                        TypeRole.CAPTION, ColorRole.TEXT_PRIMARY);
            }
        } finally {
            ctx.popOpacity();
        }
    }

    public TooltipPlacement placement() {
        return placement;
    }
}