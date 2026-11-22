package dev.oreui.components;

import dev.oreui.components.platform.IRenderContext;
import dev.oreui.components.platform.IText;
import dev.oreui.components.platform.TextMetrics;
import dev.oreui.theme.SizeToken;
import dev.oreui.theme.Border;
import dev.oreui.theme.ColorRole;
import dev.oreui.theme.Space;
import dev.oreui.theme.Motion;
import dev.oreui.theme.TypeRole;

public final class OreProgressBar extends OreWidget {
    private final ProgressStyle progressStyle;
    private float value;
    private float elapsed;
    private IText text;

    public OreProgressBar(ComponentContext context, ProgressStyle progressStyle) {
        super(context);
        this.progressStyle = progressStyle;
        style().width(SizeToken.SLIDER_WIDTH.value()).height(SizeToken.CONTROL_HEIGHT_MD.value());
    }

    public void setValue(float value) {
        this.value = Math.max(0f, Math.min(Border.HAIRLINE.value(), value));
    }

    public float value() {
        return value;
    }

    public void setText(IText text) {
        this.text = text;
    }

    @Override
    public void update(float deltaSeconds) {
        elapsed += deltaSeconds;
        super.update(deltaSeconds);
    }

    @Override
    public void renderBackground(IRenderContext ctx) {
        float x = bounds().x();
        float y = bounds().y() + (Space.XS.value() + Border.LIP_PANEL.value());
        float w = bounds().width();
        float fillWidth = Math.max(0f, (w - Border.THICK.value()) * value);

        fill(ctx, ColorRole.BORDER_OUTER, x, y, w, Space.XS.value() + Space.XXS.value());
        fill(ctx, ColorRole.SLIDER_TRACK_HIGHLIGHT, x + Border.HAIRLINE.value(), y + Border.HAIRLINE.value(), w - Border.THICK.value(), Border.THICK.value());
        fill(ctx, ColorRole.SLIDER_TRACK, x + Border.HAIRLINE.value(), y + (Border.THICK.value() + Border.HAIRLINE.value()), w - Border.THICK.value(), Border.THICK.value());
        if (progressStyle == ProgressStyle.INDETERMINATE) {
            float period = Motion.INDETERMINATE_PERIOD.millis() / 1000f;
            float sweep = (elapsed % period) / period;
            float segment = Space.XL.value();
            float segmentX = x + Border.HAIRLINE.value() + (w - segment - Border.THICK.value()) * sweep;
            fill(ctx, ColorRole.ACCENT_HIGHLIGHT, segmentX, y + Border.HAIRLINE.value(), segment, Border.THICK.value());
            fill(ctx, ColorRole.ACCENT_DEFAULT, segmentX, y + (Border.THICK.value() + Border.HAIRLINE.value()), segment, Border.THICK.value());
        } else {
            fill(ctx, ColorRole.ACCENT_HIGHLIGHT, x + Border.HAIRLINE.value(), y + Border.HAIRLINE.value(), fillWidth, Border.THICK.value());
            fill(ctx, ColorRole.ACCENT_DEFAULT, x + Border.HAIRLINE.value(), y + (Border.THICK.value() + Border.HAIRLINE.value()), fillWidth, Border.THICK.value());
            if (progressStyle == ProgressStyle.SEGMENTED) {
                for (float sx = x + Space.SM.value(); sx < x + w - Border.THICK.value(); sx += Space.SM.value()) {
                    fill(ctx, ColorRole.SURFACE_SUNKEN, sx, y + Border.HAIRLINE.value(), Border.HAIRLINE.value(), Space.XS.value());
                }
            }
        }
    }

    @Override
    public void renderForeground(IRenderContext ctx) {
        if (text == null || progressStyle == ProgressStyle.CONTINUOUS) {
            return;
        }
        TextMetrics metrics = context.textMeasurer().measure(text, TypeRole.CAPTION, 0f);
        text(ctx, text, bounds().x() + (bounds().width() - metrics.width()) * 0.5f,
                textCenterY(bounds().y(), bounds().height(), metrics),
                TypeRole.CAPTION, ColorRole.TEXT_PRIMARY);
    }
}