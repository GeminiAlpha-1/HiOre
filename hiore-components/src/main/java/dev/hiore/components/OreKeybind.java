package dev.hiore.components;

import dev.hiore.components.platform.IKeybindBridge;
import dev.hiore.components.platform.IRenderContext;
import dev.hiore.components.platform.IText;
import dev.hiore.components.platform.TextMetrics;
import dev.hiore.theme.Space;
import dev.hiore.theme.SizeToken;
import dev.hiore.theme.Border;
import dev.hiore.theme.ColorRole;
import dev.hiore.theme.TypeRole;

import java.util.function.IntConsumer;

public final class OreKeybind extends OreInteractive {
    private static final float BORDER = Border.HAIRLINE.value();

    private final IKeybindBridge bridge;
    private final KeyConflictPolicy policy;
    private int keyCode;
    private boolean conflict;
    private boolean capturing;
    private IntConsumer onChanged;

    public OreKeybind(ComponentContext context, KeyConflictPolicy policy) {
        super(context);
        this.bridge = context.keybind();
        this.policy = policy;
        style().height(SizeToken.CONTROL_HEIGHT_MD.value());
    }

    public int keyCode() {
        return keyCode;
    }

    public void setKeyCode(int keyCode) {
        this.keyCode = keyCode;
    }

    /** Registers a callback fired with the new key code after a successful capture (P47). */
    public void setOnChanged(IntConsumer onChanged) {
        this.onChanged = onChanged;
    }

    public boolean isConflict() {
        return conflict;
    }

    public void setConflict(boolean conflict) {
        this.conflict = policy == KeyConflictPolicy.WARN && conflict;
    }

    public boolean isCapturing() {
        return capturing;
    }

    @Override
    public boolean pointerDown(float x, float y) {
        if (!isEnabled() || !contains(x, y)) {
            return false;
        }
        capturing = true;
        return true;
    }

    @Override
    public boolean pointerUp(float x, float y) {
        return contains(x, y);
    }

    @Override
    public boolean keyPressed(int key, int modifiers) {
        if (capturing) {
            capturing = false;
            if (key == KeyCodes.ESCAPE) {
                // Cancel the capture: keep the previous binding, do not notify (P47).
                return true;
            }
            conflict = policy == KeyConflictPolicy.WARN && bridge.conflicts(keyCode, key);
            keyCode = key;
            if (onChanged != null) {
                onChanged.accept(key);
            }
            return true;
        }
        return super.keyPressed(key, modifiers);
    }

    @Override
    public void renderBackground(IRenderContext ctx) {
        fill(ctx, ColorRole.SURFACE_CARD, bounds().x(), bounds().y(), bounds().width(), bounds().height());
        ColorRole border = capturing ? ColorRole.FOCUS_RING
                : conflict ? ColorRole.DANGER_DEFAULT : ColorRole.BORDER_OUTER;
        outline(ctx, border, bounds().x(), bounds().y(), bounds().width(), bounds().height(),
                capturing ? Border.THICK.value() : BORDER);
        fill(ctx, ColorRole.BEVEL_LIGHT, bounds().x() + Border.HAIRLINE.value(), bounds().y() + Border.HAIRLINE.value(),
                bounds().width() - Border.THICK.value(), Border.HAIRLINE.value());
        fill(ctx, ColorRole.BEVEL_DARK, bounds().x() + Border.HAIRLINE.value(), bounds().y() + bounds().height() - Border.THICK.value(),
                bounds().width() - Border.THICK.value(), Border.HAIRLINE.value());
        drawFocus(ctx);
    }

    @Override
    public void renderForeground(IRenderContext ctx) {
        IText label = new LiteralText(capturing ? "…" : bridge.displayName(keyCode));
        TextMetrics metrics = context.textMeasurer().measure(label, TypeRole.LABEL, 0f);
        text(ctx, label, bounds().x() + (Space.XS.value() + Space.XXS.value()),
                bounds().y() + textCenterY(Border.HAIRLINE.value(), Math.max(Border.HAIRLINE.value(), bounds().height() - Border.THICK.value()), metrics),
                TypeRole.LABEL, conflict ? ColorRole.DANGER_DEFAULT : ColorRole.TEXT_PRIMARY);
        if (conflict) {
            IText mark = new LiteralText("!");
            text(ctx, mark, bounds().right() - (Space.SM.value() + Space.XXS.value()),
                    bounds().y() + textCenterY(Border.HAIRLINE.value(), Math.max(Border.HAIRLINE.value(), bounds().height() - Border.THICK.value()), metrics),
                    TypeRole.LABEL, ColorRole.DANGER_DEFAULT);
        }
    }
}