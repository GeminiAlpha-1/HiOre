package dev.hiore.components;

import dev.hiore.components.platform.IRenderContext;
import dev.hiore.theme.SizeToken;
import dev.hiore.theme.Border;
import dev.hiore.theme.ColorRole;
import dev.hiore.theme.Space;
import dev.hiore.theme.SoundRole;

import java.util.function.Consumer;

public final class OreToggle extends OreInteractive {
    private boolean on;
    private Consumer<Boolean> onChanged;

    public OreToggle(ComponentContext context) {
        super(context);
        style().width(SizeToken.TOAST_MIN_HEIGHT.value()).height(Space.LG.value());
    }

    public boolean isOn() {
        return on;
    }

    /** Silent setter (no callback) for programmatic/initial state. */
    public void setOn(boolean on) {
        this.on = on;
    }

    /** Registers a callback fired with the new state after the user toggles the control (P47). */
    public void setOnChanged(Consumer<Boolean> onChanged) {
        this.onChanged = onChanged;
    }

    @Override
    protected void activate() {
        setOn(!on);
        if (onChanged != null) {
            onChanged.accept(on);
        }
        context.sound().play(on ? SoundRole.TOGGLE_ON : SoundRole.TOGGLE_OFF, Border.HAIRLINE.value(), Border.HAIRLINE.value());
    }

    @Override
    public void renderBackground(IRenderContext ctx) {
        float ox = bounds().x() + (bounds().width() - SizeToken.TAB_HEIGHT_LG.value()) * 0.5f;
        float oy = bounds().y() + (bounds().height() - SizeToken.TOGGLE_THUMB.value()) * 0.5f;
        float trackX = on ? ox : ox + SizeToken.TOGGLE_THUMB.value();
        float trackY = oy + Border.HAIRLINE.value();
        fill(ctx, ColorRole.BORDER_OUTER, trackX, trackY, SizeToken.TOGGLE_TRACK.value(), SizeToken.TOGGLE_TRACK.value());
        fill(ctx, on ? ColorRole.ACCENT_HIGHLIGHT : ColorRole.SWITCH_TRACK_HIGHLIGHT,
                trackX + Border.HAIRLINE.value(), trackY + Border.HAIRLINE.value(), (SizeToken.TOGGLE_TRACK.value() - Border.THICK.value()), (SizeToken.TOGGLE_TRACK.value() - Border.THICK.value()));
        fill(ctx, on ? ColorRole.ACCENT_DEFAULT : ColorRole.SWITCH_TRACK,
                trackX + Border.THICK.value(), trackY + Border.THICK.value(), (SizeToken.TOGGLE_TRACK.value() - Space.XS.value()), (SizeToken.TOGGLE_TRACK.value() - Space.XS.value()));

        float thumbX = on ? ox + SizeToken.TOGGLE_TRACK.value() : ox;
        fill(ctx, ColorRole.BORDER_OUTER, thumbX, oy, SizeToken.TOGGLE_THUMB.value(), SizeToken.TOGGLE_THUMB.value());
        fill(ctx, ColorRole.SWITCH_THUMB_HIGHLIGHT, thumbX + Border.HAIRLINE.value(), oy + Border.HAIRLINE.value(), SizeToken.TOGGLE_TRACK.value(), SizeToken.TOGGLE_TRACK.value());
        fill(ctx, ColorRole.SWITCH_THUMB, thumbX + Border.THICK.value(), oy + Border.THICK.value(), (SizeToken.TOGGLE_TRACK.value() - Border.THICK.value()), (SizeToken.TOGGLE_THUMB.value() - Space.XS.value() - Border.HAIRLINE.value()));
        fill(ctx, ColorRole.SWITCH_THUMB_SHADOW, thumbX + Border.HAIRLINE.value(), oy + Space.MD.value(), SizeToken.TOGGLE_TRACK.value(), Border.THICK.value());
        drawFocus(ctx);
    }
}