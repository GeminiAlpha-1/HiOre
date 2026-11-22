package dev.oreui.components;

import dev.oreui.components.platform.IRenderContext;
import dev.oreui.theme.Border;
import dev.oreui.theme.ColorRole;
import dev.oreui.theme.Space;
import dev.oreui.theme.ControlState;
import dev.oreui.theme.SoundRole;

public final class OreChoiceBox extends OreInteractive {
    private final ChoiceMode mode;
    private boolean selected;

    public OreChoiceBox(ComponentContext context, ChoiceMode mode) {
        super(context);
        this.mode = mode;
        style().width(Space.LG.value()).height(Space.LG.value());
    }

    public boolean isSelected() {
        return selected;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    @Override
    protected void activate() {
        if (mode == ChoiceMode.RADIO_SINGLE) {
            selected = true;
        } else {
            selected = !selected;
        }
        context.sound().play(selected ? SoundRole.TOGGLE_ON : SoundRole.TOGGLE_OFF, Border.HAIRLINE.value(), Border.HAIRLINE.value());
    }

    @Override
    public void renderBackground(IRenderContext ctx) {
        if (mode == ChoiceMode.RADIO_SINGLE) {
            renderRadio(ctx);
        } else {
            renderCheckbox(ctx);
        }
        if (state() == ControlState.FOCUSED) {
            drawFocus(ctx);
        }
    }

    private void renderCheckbox(IRenderContext ctx) {
        float x = bounds().x() + Border.THICK.value();
        float y = bounds().y() + Border.THICK.value();
        ColorRole background = selected ? ColorRole.ACCENT_DEFAULT : ColorRole.CHECKBOX_TRACK;
        ColorRole highlight = selected ? ColorRole.ACCENT_HIGHLIGHT : ColorRole.CHECKBOX_TRACK_HIGHLIGHT;
        fill(ctx, background, x, y, Space.MD.value(), Space.MD.value());
        outline(ctx, ColorRole.BORDER_OUTER, x, y, Space.MD.value(), Space.MD.value(), Border.HAIRLINE.value());
        fill(ctx, highlight, x + Border.HAIRLINE.value(), y + Border.HAIRLINE.value(), (Space.SM.value() + Space.XXS.value()), Border.HAIRLINE.value());
        fill(ctx, highlight, x + Border.HAIRLINE.value(), y + Border.HAIRLINE.value(), Border.HAIRLINE.value(), (Space.SM.value() + Space.XXS.value()));
        fill(ctx, highlight, x + (Space.SM.value() + Space.XXS.value()), y + Border.HAIRLINE.value(), Border.HAIRLINE.value(), (Space.SM.value() + Space.XXS.value()));
        fill(ctx, highlight, x + Border.HAIRLINE.value(), y + (Space.SM.value() + Space.XXS.value()), (Space.SM.value() + Space.XXS.value()), Border.HAIRLINE.value());
        if (selected) {
            fill(ctx, ColorRole.TEXT_ON_ACCENT, x + (Border.THICK.value() + Border.HAIRLINE.value()), y + (Border.THICK.value() + Border.HAIRLINE.value()), (Space.XS.value() + Space.XXS.value()), Space.XS.value() + Space.XXS.value());
        }
    }

    private void renderRadio(IRenderContext ctx) {
        float x = bounds().x() + Border.THICK.value();
        float y = bounds().y() + Border.THICK.value();
        ColorRole background = selected ? ColorRole.ACCENT_DEFAULT : ColorRole.CHECKBOX_TRACK;
        ColorRole highlight = selected ? ColorRole.ACCENT_HIGHLIGHT : ColorRole.CHECKBOX_TRACK_HIGHLIGHT;
        diamond(ctx, ColorRole.BORDER_OUTER, x, y, 12);
        diamond(ctx, highlight, x + Border.HAIRLINE.value(), y + Border.HAIRLINE.value(), 10);
        diamond(ctx, background, x + Border.THICK.value(), y + Border.THICK.value(), 8);
        if (selected) {
            diamond(ctx, ColorRole.TEXT_ON_ACCENT, x + Space.XS.value(), y + Space.XS.value(), 4);
        }
    }

    private void diamond(IRenderContext ctx, ColorRole role, float x, float y, int size) {
        for (int row = 0; row < size; row++) {
            int inset = Math.min(row, size - 1 - row);
            int start = (size - 1) / 2 - inset;
            fill(ctx, role, x + start, y + row, size - start * 2, Border.HAIRLINE.value());
        }
    }
}