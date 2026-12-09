package dev.hiore.components;

import dev.hiore.components.platform.IRenderContext;

/**
 * Pure layout grouping container (E1). It draws no background, border or shadow: it only
 * participates in layout, so children can be positioned/constrained without introducing an
 * extra visual layer. When {@link #clipChildren(boolean)} is enabled it clips its children to its
 * own bounds.
 */
public final class OreBox extends OreWidget {
    private boolean clipChildren;

    public OreBox(ComponentContext context) {
        super(context);
    }

    public OreBox clipChildren(boolean clip) {
        this.clipChildren = clip;
        return this;
    }

    public boolean clipsChildren() {
        return clipChildren;
    }

    @Override
    public void renderBackground(IRenderContext ctx) {
        if (clipChildren) {
            ctx.pushClip(bounds());
            try {
                super.renderBackground(ctx);
            } finally {
                ctx.popClip();
            }
        } else {
            super.renderBackground(ctx);
        }
    }

    @Override
    public void renderForeground(IRenderContext ctx) {
        if (clipChildren) {
            ctx.pushClip(bounds());
            try {
                super.renderForeground(ctx);
            } finally {
                ctx.popClip();
            }
        } else {
            super.renderForeground(ctx);
        }
    }
}