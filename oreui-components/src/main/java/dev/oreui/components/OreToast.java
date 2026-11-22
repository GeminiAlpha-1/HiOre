package dev.oreui.components;

import dev.oreui.components.platform.IRenderContext;
import dev.oreui.components.platform.IText;
import dev.oreui.components.platform.TextMetrics;
import dev.oreui.theme.SizeToken;
import dev.oreui.theme.Border;
import dev.oreui.theme.ColorRole;
import dev.oreui.theme.Space;
import dev.oreui.theme.TypeRole;

public final class OreToast extends OreWidget {
    private final IText text;
    private final ToastSeverity severity;
    private float remaining;

    public OreToast(ComponentContext context, IText text, ToastSeverity severity) {
        super(context);
        this.text = text;
        this.severity = severity;
        style().width(SizeToken.TOAST_WIDTH.value()).height(SizeToken.TOAST_MIN_HEIGHT.value());
    }

    public void show(float seconds) {
        remaining = seconds;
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
        remaining = Math.max(0f, remaining - deltaSeconds);
    }

    @Override
    public void renderBackground(IRenderContext ctx) {
        if (remaining <= 0f) {
            return;
        }
        fill(ctx, ColorRole.SURFACE_CARD, bounds().x(), bounds().y(), bounds().width(), bounds().height());
        outline(ctx, ColorRole.BORDER_OUTER, bounds().x(), bounds().y(), bounds().width(), bounds().height(), Border.HAIRLINE.value());
        fill(ctx, ColorRole.BEVEL_LIGHT, bounds().x() + (Space.XS.value() + Border.HAIRLINE.value()), bounds().y() + Border.HAIRLINE.value(),
                bounds().width() - (Space.XS.value() + Space.XXS.value()), Border.HAIRLINE.value());
        fill(ctx, ColorRole.BEVEL_DARK, bounds().x() + (Space.XS.value() + Border.HAIRLINE.value()), bounds().y() + bounds().height() - Border.THICK.value(),
                bounds().width() - (Space.XS.value() + Space.XXS.value()), Border.HAIRLINE.value());
        fill(ctx, accent(), bounds().x() + Border.HAIRLINE.value(), bounds().y() + Border.HAIRLINE.value(), Space.XS.value(), bounds().height() - Border.THICK.value());
    }

    @Override
    public void renderForeground(IRenderContext ctx) {
        if (remaining <= 0f) {
            return;
        }
        TextMetrics metrics = context.textMeasurer().measure(text, TypeRole.LABEL, 0f);
        text(ctx, text, bounds().x() + (Space.SM.value() + Space.XXS.value()),
                textCenterY(bounds().y() + Border.HAIRLINE.value(), Math.max(Border.HAIRLINE.value(), bounds().height() - Border.THICK.value()), metrics),
                TypeRole.LABEL, ColorRole.TEXT_PRIMARY);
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