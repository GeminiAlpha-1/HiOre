package dev.oreui.components;

import dev.oreui.components.platform.IRenderContext;
import dev.oreui.components.platform.IText;
import dev.oreui.components.platform.TextMetrics;
import dev.oreui.core.anim.Easings;
import dev.oreui.core.geom.Rect2f;
import dev.oreui.theme.SizeToken;
import dev.oreui.theme.Border;
import dev.oreui.theme.ColorRole;
import dev.oreui.theme.Motion;
import dev.oreui.theme.Space;
import dev.oreui.theme.TypeRole;

public final class OreModal extends OreWidget {
    private final IText title;
    private final IText body;
    private final ModalSize modalSize;
    private final Rect2f viewport = new Rect2f();
    private boolean open;
    private boolean focusLocked;
    private float age;

    private static final float ENTER_SECONDS = Motion.SLOW.millis() / 1000f;

    public OreModal(ComponentContext context, IText title, IText body, ModalSize modalSize) {
        super(context);
        this.title = title;
        this.body = body;
        this.modalSize = modalSize;
        style().width(modalSize.fullscreen() ? 0f : modalSize.width())
                .height(modalSize.height());
    }

    public boolean isOpen() {
        return open;
    }

    public void setOpen(boolean open) {
        if (open && !this.open) {
            age = 0f;
        }
        this.open = open;
        focusLocked = open;
    }

    @Override
    public void update(float deltaSeconds) {
        if (open && age < ENTER_SECONDS) {
            age = Math.min(ENTER_SECONDS, age + deltaSeconds);
        }
        super.update(deltaSeconds);
    }

    private float alpha() {
        if (!open) {
            return 0f;
        }
        return Easings.ORE_ENTER.apply(Math.min(1f, age / ENTER_SECONDS));
    }

    public boolean isFocusLocked() {
        return focusLocked;
    }

    public void setViewport(Rect2f viewport) {
        this.viewport.set(viewport);
    }

    private Rect2f area() {
        return viewport.isEmpty() ? bounds() : viewport;
    }

    private float panelHeight(Rect2f area) {
        return modalSize.fullscreen()
                ? Math.max(0f, area.height() - Space.LG.value())
                : Math.min(modalSize.height(), area.height() - Space.LG.value());
    }

    @Override
    public boolean pointerDown(float x, float y) {
        if (open && area().contains(x, y)) {
            setOpen(false);
            return true;
        }
        return false;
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
            fill(ctx, ColorRole.BACKDROP, area.x(), area.y(), area.width(), area.height());
            float w = modalSize.fullscreen()
                    ? area.width() - Space.LG.value() : Math.min(modalSize.width(), area.width() - Space.LG.value());
            float h = panelHeight(area);
            float x = area.x() + (area.width() - w) * 0.5f;
            float y = area.y() + (area.height() - h) * 0.5f;
            fill(ctx, ColorRole.SURFACE_BASE, x, y, w, h);
            outline(ctx, ColorRole.BORDER_OUTER, x, y, w, h, Border.HAIRLINE.value());
            fill(ctx, ColorRole.BEVEL_LIGHT, x + Border.HAIRLINE.value(), y + Border.HAIRLINE.value(), w - Border.THICK.value(), Border.HAIRLINE.value());
            fill(ctx, ColorRole.BEVEL_LIGHT, x + Border.HAIRLINE.value(), y + Border.HAIRLINE.value(), Border.HAIRLINE.value(), h - Border.THICK.value());
            fill(ctx, ColorRole.BEVEL_LIGHT, x + w - Border.THICK.value(), y + Border.HAIRLINE.value(), Border.HAIRLINE.value(), h - Border.THICK.value());
            fill(ctx, ColorRole.BEVEL_DARK, x + Border.HAIRLINE.value(), y + h - Border.THICK.value(), w - Border.THICK.value(), Border.HAIRLINE.value());
            fill(ctx, ColorRole.SURFACE_RAISED_DEFAULT, x + w - (SizeToken.MODAL_OK_W.value() + Space.SM.value() + Space.XXS.value()), y + h - SizeToken.SLOT_LARGE.value(), SizeToken.MODAL_OK_W.value(), SizeToken.SLOT_STANDARD.value());
            outline(ctx, ColorRole.BORDER_OUTER, x + w - (SizeToken.MODAL_OK_W.value() + Space.SM.value() + Space.XXS.value()), y + h - SizeToken.SLOT_LARGE.value(), SizeToken.MODAL_OK_W.value(), SizeToken.SLOT_STANDARD.value(), Border.HAIRLINE.value());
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
        ctx.pushOpacity(alpha);
        try {
            float w = modalSize.fullscreen()
                    ? area.width() - Space.LG.value() : Math.min(modalSize.width(), area.width() - Space.LG.value());
            float h = panelHeight(area);
            float modalX = area.x() + (area.width() - w) * 0.5f;
            float modalY = area.y() + (area.height() - h) * 0.5f;
            text(ctx, title, modalX + Space.MD.value(), modalY + Space.MD.value(), TypeRole.TITLE, ColorRole.TEXT_PRIMARY);
            text(ctx, body, modalX + Space.MD.value(), modalY + SizeToken.MODAL_BODY_Y.value(), TypeRole.BODY, ColorRole.TEXT_SECONDARY);
            TextMetrics okMetrics = context.textMeasurer()
                    .measure(new LiteralText("OK"), TypeRole.LABEL, 0f);
            float okX = modalX + w - (SizeToken.MODAL_OK_W.value() + Space.SM.value() + Space.XXS.value()) + (SizeToken.MODAL_OK_W.value() - okMetrics.width()) * 0.5f;
            float okY = textCenterY(modalY + h - SizeToken.SLOT_LARGE.value(), SizeToken.SLOT_STANDARD.value(), okMetrics);
            text(ctx, new LiteralText("OK"), okX, okY, TypeRole.LABEL, ColorRole.TEXT_PRIMARY);
        } finally {
            ctx.popOpacity();
        }
    }

    public ModalSize modalSize() {
        return modalSize;
    }
}