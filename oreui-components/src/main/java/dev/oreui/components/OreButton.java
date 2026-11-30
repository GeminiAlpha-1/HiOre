package dev.oreui.components;

import dev.oreui.components.platform.IRenderContext;
import dev.oreui.components.platform.IText;
import dev.oreui.components.platform.TextMetrics;
import dev.oreui.core.color.ColorMath;
import dev.oreui.core.text.TextGeometry;
import dev.oreui.core.text.TextMeasure;
import dev.oreui.theme.ButtonVariant;
import dev.oreui.theme.Border;
import dev.oreui.theme.ColorRole;
import dev.oreui.theme.ControlState;
import dev.oreui.theme.Space;
import dev.oreui.theme.StateStyle;
import dev.oreui.theme.TypeRole;

public final class OreButton extends OreInteractive {
    private static final float HAIRLINE = Border.HAIRLINE.value();
    private static final float THICK = Border.THICK.value();

    private final ButtonVariant variant;
    private final ControlSize size;
    private IText text;
    private final Runnable action;

    public OreButton(ComponentContext context, ButtonVariant variant, ControlSize size,
                     IText text, Runnable action) {
        super(context);
        this.variant = variant;
        this.size = size;
        this.text = text;
        this.action = action == null ? () -> {
        } : action;
        style().height(size.height());
    }

    public void setText(IText text) {
        this.text = text;
    }

    @Override
    protected int color(ColorRole role) {
        float progress = transition();
        if (progress >= 1f) {
            return super.color(role);
        }
        StateStyle current = context.theme().state(variant, state());
        StateStyle previous = context.theme().state(variant, transitionFrom());
        ColorRole from = previousRole(role, current, previous);
        if (from == null) {
            return super.color(role);
        }
        return ColorMath.lerp(super.color(from), super.color(role), progress);
    }

    private static ColorRole previousRole(ColorRole role, StateStyle current, StateStyle previous) {
        if (role == current.background()) {
            return previous.background();
        }
        if (role == current.bevelLight()) {
            return previous.bevelLight();
        }
        if (role == current.bevelDark()) {
            return previous.bevelDark();
        }
        if (role == current.lip()) {
            return previous.lip();
        }
        if (role == current.text()) {
            return previous.text();
        }
        if (role == current.focusRing()) {
            return previous.focusRing();
        }
        return null;
    }

    @Override
    public void renderBackground(IRenderContext ctx) {
        StateStyle state = context.theme().state(variant, state());
        float x = bounds().x();
        float y = bounds().y();
        float w = bounds().width();
        float h = bounds().height();
        int offset = state.offsetY();
        if (variant != ButtonVariant.GHOST) {
            float faceTop = y + offset;
            float faceHeight = h - offset;
            fill(ctx, state.background(), x + HAIRLINE, faceTop + HAIRLINE, w - THICK, faceHeight - THICK);
            fill(ctx, state.bevelLight(), x + HAIRLINE, faceTop + HAIRLINE, w - THICK, HAIRLINE);
            float bottomHighlight = y + h - THICK - HAIRLINE + offset;
            float railTop = faceTop + THICK;
            float railBottom = Math.min(y + h - HAIRLINE, bottomHighlight);
            fill(ctx, state.bevelLight(), x + HAIRLINE, railTop, HAIRLINE, railBottom - railTop);
            fill(ctx, state.bevelLight(), x + w - THICK, railTop, HAIRLINE, railBottom - railTop);
            if (bottomHighlight < y + h - HAIRLINE) {
                fill(ctx, state.bevelLight(), x + HAIRLINE, bottomHighlight, w - THICK, HAIRLINE);
            }
            if (offset == 0 && state.lipHeight() > 0) {
                fill(ctx, state.lip(), x + HAIRLINE, y + h - state.lipHeight(), w - THICK, state.lipHeight());
            }
            fill(ctx, ColorRole.BORDER_OUTER, x, faceTop, w, HAIRLINE);
            fill(ctx, ColorRole.BORDER_OUTER, x, y + h - HAIRLINE, w, HAIRLINE);
            fill(ctx, ColorRole.BORDER_OUTER, x, faceTop + HAIRLINE, HAIRLINE, faceHeight - THICK);
            fill(ctx, ColorRole.BORDER_OUTER, x + w - HAIRLINE, faceTop + HAIRLINE, HAIRLINE, faceHeight - THICK);
        } else {
            fill(ctx, state.background(), x, y, w, h);
        }
        drawFocus(ctx);
    }

    @Override
    public void renderForeground(IRenderContext ctx) {
        StateStyle state = context.theme().state(variant, state());
        TypeRole fontRole = variant == ButtonVariant.HERO ? TypeRole.TITLE : TypeRole.LABEL;
        float padding = context.theme().space(Space.XS);
        float maxWidth = Math.max(Border.HAIRLINE.value(), bounds().width() - padding * Border.THICK.value());
        TextMeasure measure = value -> context.textMeasurer()
                .measure(new LiteralText(value.toString()), fontRole, 0f).width();
        String clipped = TextGeometry.ellipsize(context.textSource().resolve(text), maxWidth, measure);
        if (variant == ButtonVariant.HERO) {
            clipped = asciiOnly(clipped);
        }
        TextMetrics metrics = context.textMeasurer()
                .measure(new LiteralText(clipped), fontRole, 0f);
        float x = bounds().x() + (bounds().width() - metrics.width()) * 0.5f;
        int offset = state.offsetY();
        float innerTop = bounds().y() + offset + Border.THICK.value();
        float innerBottom = Math.min(bounds().y() + bounds().height() - Border.HAIRLINE.value(),
                bounds().y() + bounds().height() - (Border.THICK.value() + Border.HAIRLINE.value()) + offset);
        float y = textCenterY(innerTop, Math.max(Border.HAIRLINE.value(), innerBottom - innerTop), metrics);
        if (variant == ButtonVariant.HERO) {
            textClipped(ctx, new LiteralText(clipped), x + Border.THICK.value(), y + Border.THICK.value(), fontRole,
                    ColorRole.TEXT_SHADOW, bounds());
        }
        textClipped(ctx, new LiteralText(clipped), x, y, fontRole, state.text(), bounds());
    }

    private static String asciiOnly(String value) {
        boolean ascii = true;
        for (int i = 0; i < value.length(); i++) {
            if (value.charAt(i) > 0x7E) {
                ascii = false;
                break;
            }
        }
        if (ascii) {
            return value;
        }
        StringBuilder filtered = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            filtered.append(c >= 0x20 && c <= 0x7E ? c : '?');
        }
        return filtered.toString();
    }

    @Override
    protected void activate() {
        action.run();
        context.sound().play(dev.oreui.theme.SoundRole.CLICK, Border.HAIRLINE.value(), Border.HAIRLINE.value());
    }

    public ButtonVariant variant() {
        return variant;
    }

    public ControlSize size() {
        return size;
    }
}