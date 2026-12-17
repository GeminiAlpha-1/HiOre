package dev.hiore.components;

import dev.hiore.components.platform.IGameObjectRenderer;
import dev.hiore.components.platform.IGameObjectRenderer.IFluidHandle;
import dev.hiore.components.platform.IRenderContext;
import dev.hiore.core.geom.Rect2f;
import dev.hiore.theme.SizeToken;
import dev.hiore.theme.Border;
import dev.hiore.theme.ColorRole;
import dev.hiore.theme.Space;

public final class OreFluidSlot extends OreWidget {
    private static final float BORDER = Border.HAIRLINE.value();
    private static final float GAUGE_LONG = 0.4f;
    private static final float GAUGE_SHORT = 0.2f;

    private final Rect2f fluidRect = new Rect2f();
    private IFluidHandle fluid;
    private float level;

    public OreFluidSlot(ComponentContext context) {
        super(context);
        style().width(SizeToken.SLOT_STANDARD.value()).height(SizeToken.SLOT_STANDARD.value());
    }

    public IFluidHandle fluid() {
        return fluid;
    }

    public void setFluid(IFluidHandle fluid) {
        this.fluid = fluid;
    }

    public float level() {
        return level;
    }

    public void setLevel(float level) {
        this.level = Math.max(0f, Math.min(Border.HAIRLINE.value(), level));
    }

    @Override
    public void renderBackground(IRenderContext ctx) {
        float x = bounds().x();
        float y = bounds().y();
        float w = bounds().width();
        float h = bounds().height();
        fill(ctx, ColorRole.SURFACE_SUNKEN, x, y, w, h);
        fill(ctx, ColorRole.WELL_SHADOW, x, y, w, Border.THICK.value());
        fill(ctx, ColorRole.WELL_RIM, x, y + h - BORDER, w, BORDER);
        outline(ctx, ColorRole.BORDER_OUTER, x, y, w, h, BORDER);

        if (level > 0f) {
            float inner = h - BORDER * Border.THICK.value();
            float fillHeight = inner * level;
            fill(ctx, ColorRole.PROGRESS_FILL, x + BORDER, y + h - BORDER - fillHeight,
                    w - BORDER * Border.THICK.value(), fillHeight);
            fill(ctx, ColorRole.PROGRESS_FILL_LIP, x + BORDER, y + h - BORDER - fillHeight,
                    w - BORDER * Border.THICK.value(), BORDER);
            IGameObjectRenderer renderer = context.gameObjectRenderer();
            if (renderer != null && fluid != null) {
                fluidRect.set(x + BORDER, y + h - BORDER - fillHeight,
                        w - BORDER * Border.THICK.value(), fillHeight);
                renderer.submitFluid(fluid, fluidRect);
            }
        }

        float gaugeX = x + BORDER;
        float gaugeTop = y + BORDER + Border.HAIRLINE.value();
        float gaugeBottom = y + h - BORDER - Border.HAIRLINE.value();
        int ticks = 4;
        for (int i = 0; i <= ticks; i++) {
            float ty = gaugeBottom - (gaugeBottom - gaugeTop) * i / ticks;
            float length = i == 0 || i == ticks ? Space.XS.value() : Border.THICK.value();
            fill(ctx, ColorRole.BORDER_OUTER, gaugeX, ty, length, Border.HAIRLINE.value());
        }
    }

    @Override
    public void renderForeground(IRenderContext ctx) {
        super.renderForeground(ctx);
    }
}