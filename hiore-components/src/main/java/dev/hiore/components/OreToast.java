package dev.hiore.components;

import dev.hiore.components.platform.IRenderContext;
import dev.hiore.components.platform.IText;
import dev.hiore.components.platform.TextMetrics;
import dev.hiore.theme.Border;
import dev.hiore.theme.ColorRole;
import dev.hiore.theme.Motion;
import dev.hiore.theme.SizeToken;
import dev.hiore.theme.Space;
import dev.hiore.theme.TypeRole;

public final class OreToast extends OreWidget {
    private static final float FADE_IN_SECONDS = Motion.SLOW.millis() / 1000f;
    private static final float FADE_OUT_SECONDS = Motion.FAST.millis() / 1000f;

    private final IText text;
    private final ToastSeverity severity;
    private float remaining;
    private float age;

    public OreToast(ComponentContext context, IText text, ToastSeverity severity) {
        super(context);
        this.text = text;
        this.severity = severity;
        style().width(SizeToken.TOAST_WIDTH.value()).height(SizeToken.TOAST_MIN_HEIGHT.value());
    }

    public void show() {
        show(Motion.TOAST_DWELL.millis() / 1000f);
    }

    public void show(float seconds) {
        remaining = seconds;
        age = 0f;
    }

    public float remaining() {
        return remaining;
    }

    public String key() {
        return text.key();
    }

    public ToastSeverity severity() {
        return severity;
    }

    @Override
    public void update(float deltaSeconds) {
        if (remaining <= 0f) {
            return;
        }
        age += deltaSeconds;
        remaining = Math.max(0f, remaining - deltaSeconds);
    }

    private float alpha() {
        if (remaining <= 0f) {
            return 0f;
        }
        float fadeIn = Math.min(1f, age / FADE_IN_SECONDS);
        float fadeOut = Math.min(1f, remaining / FADE_OUT_SECONDS);
        return Math.min(fadeIn, fadeOut);
    }

    @Override
    public void renderBackground(IRenderContext ctx) {
        float alpha = alpha();
        if (alpha <= 0f) {
            return;
        }
        ctx.pushOpacity(alpha);
        try {
            fill(ctx, ColorRole.SURFACE_CARD, bounds().x(), bounds().y(), bounds().width(), bounds().height());
            outline(ctx, ColorRole.BORDER_OUTER, bounds().x(), bounds().y(), bounds().width(), bounds().height(), Border.HAIRLINE.value());
            fill(ctx, ColorRole.BEVEL_LIGHT, bounds().x() + (Space.XS.value() + Border.HAIRLINE.value()), bounds().y() + Border.HAIRLINE.value(),
                    bounds().width() - (Space.XS.value() + Space.XXS.value()), Border.HAIRLINE.value());
            fill(ctx, ColorRole.BEVEL_DARK, bounds().x() + (Space.XS.value() + Border.HAIRLINE.value()), bounds().y() + bounds().height() - Border.THICK.value(),
                    bounds().width() - (Space.XS.value() + Space.XXS.value()), Border.HAIRLINE.value());
            fill(ctx, accent(), bounds().x() + Border.HAIRLINE.value(), bounds().y() + Border.HAIRLINE.value(), Space.XS.value(), bounds().height() - Border.THICK.value());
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
        TextMetrics metrics = context.textMeasurer().measure(text, TypeRole.LABEL, 0f);
        ctx.pushOpacity(alpha);
        try {
            text(ctx, text, bounds().x() + (Space.SM.value() + Space.XXS.value()),
                    textCenterY(bounds().y() + Border.HAIRLINE.value(), Math.max(Border.HAIRLINE.value(), bounds().height() - Border.THICK.value()), metrics),
                    TypeRole.LABEL, ColorRole.TEXT_PRIMARY);
        } finally {
            ctx.popOpacity();
        }
    }

    private ColorRole accent() {
        return switch (severity) {
            case NEUTRAL -> ColorRole.SURFACE_RAISED_DEFAULT;
            case INFO -> ColorRole.TOAST_INFO_ACCENT;
            case SUCCESS -> ColorRole.TOAST_SUCCESS_ACCENT;
            case WARNING -> ColorRole.TOAST_WARNING_ACCENT;
            case ERROR -> ColorRole.TOAST_ERROR_ACCENT;
        };
    }
}