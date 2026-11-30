package dev.oreui.components;

import dev.oreui.components.platform.IRenderContext;
import dev.oreui.components.platform.IText;
import dev.oreui.components.platform.TextMetrics;
import dev.oreui.components.render.CustomRenderContext;
import dev.oreui.components.render.OreCustomRender;
import dev.oreui.core.geom.Rect2f;
import dev.oreui.layout.LayoutNode;
import dev.oreui.layout.LayoutStyle;
import dev.oreui.theme.Border;
import dev.oreui.theme.ColorRole;
import dev.oreui.theme.Radius;
import dev.oreui.theme.SizeToken;
import dev.oreui.theme.Space;
import dev.oreui.theme.TypeRole;

import java.util.ArrayList;
import java.util.List;

public abstract class OreWidget {
    protected final ComponentContext context;
    private final LayoutNode layout = new LayoutNode();
    private final Rect2f bounds = new Rect2f();
    private final Rect2f scratch = new Rect2f();
    private final List<OreWidget> children = new ArrayList<>();
    private OreWidget parent;
    private OverlayManager overlayManager;
    private WidgetFailure failure;
    private RenderView customView;

    protected OreWidget(ComponentContext context) {
        this.context = context;
    }

    public LayoutNode layoutNode() {
        return layout;
    }

    public LayoutStyle style() {
        return layout.style();
    }

    public Rect2f bounds() {
        return bounds;
    }

    public List<OreWidget> children() {
        return children;
    }

    public OreWidget parent() {
        return parent;
    }

    public boolean isQuarantined() {
        return failure != null;
    }

    public WidgetFailure failure() {
        return failure;
    }

    void quarantine(String phase, Throwable cause) {
        if (failure == null) {
            failure = new WidgetFailure(this, phase, cause);
        }
    }

    public OreWidget addChild(OreWidget child) {
        if (child == this) {
            throw new IllegalArgumentException("widget cannot be its own child");
        }
        if (child.parent == this) {
            return this;
        }
        if (child.parent != null) {
            child.parent.removeChild(child);
        }
        child.parent = this;
        children.add(child);
        layout.addChild(child.layout);
        if (overlayManager != null) {
            child.setOverlayManager(overlayManager);
        }
        return this;
    }

    public boolean removeChild(OreWidget child) {
        if (child.parent != this) {
            return false;
        }
        children.remove(child);
        child.parent = null;
        layout.removeChild(child.layout);
        return true;
    }

    public void syncFrames() {
        if (isQuarantined()) {
            return;
        }
        bounds.set(layout.frame());
        for (OreWidget child : children) {
            if (child.isQuarantined()) {
                continue;
            }
            try {
                child.syncFrames();
            } catch (Throwable throwable) {
                child.quarantine("layout", throwable);
            }
        }
    }

    public void update(float deltaSeconds) {
        if (isQuarantined()) {
            return;
        }
        for (OreWidget child : children) {
            if (child.isQuarantined()) {
                continue;
            }
            try {
                child.update(deltaSeconds);
            } catch (Throwable throwable) {
                child.quarantine("update", throwable);
            }
        }
    }

    public void renderBackground(IRenderContext ctx) {
        if (isQuarantined()) {
            return;
        }
        for (OreWidget child : children) {
            if (child.isQuarantined()) {
                continue;
            }
            try {
                child.renderBackground(ctx);
            } catch (Throwable throwable) {
                child.quarantine("renderBackground", throwable);
            }
        }
    }

    public void renderForeground(IRenderContext ctx) {
        if (isQuarantined()) {
            return;
        }
        for (OreWidget child : children) {
            if (child.isQuarantined()) {
                continue;
            }
            try {
                child.renderForeground(ctx);
            } catch (Throwable throwable) {
                child.quarantine("renderForeground", throwable);
            }
        }
    }

    public OreWidget hitTest(float x, float y) {
        if (isQuarantined()) {
            return null;
        }
        for (int i = children.size() - 1; i >= 0; i--) {
            OreWidget child = children.get(i);
            if (child.isQuarantined()) {
                continue;
            }
            try {
                if (child.contains(x, y)) {
                    OreWidget hit = child.hitTest(x, y);
                    if (hit != null) {
                        return hit;
                    }
                }
            } catch (Throwable throwable) {
                child.quarantine("hitTest", throwable);
            }
        }
        return contains(x, y) ? this : null;
    }

    public boolean contains(float x, float y) {
        if (isQuarantined()) {
            return false;
        }
        try {
            return !bounds.isEmpty() && x >= bounds.x() && x < bounds.right()
                    && y >= bounds.y() && y < bounds.bottom();
        } catch (Throwable throwable) {
            quarantine("contains", throwable);
            return false;
        }
    }

    public boolean isFocusable() {
        return false;
    }

    public boolean isFocused() {
        return false;
    }

    public void setFocused(boolean focused) {
    }

    public void setHovered(boolean hovered) {
    }

    public boolean pointerDown(float x, float y) {
        return false;
    }

    public boolean pointerMove(float x, float y) {
        return false;
    }

    public boolean pointerUp(float x, float y) {
        return false;
    }

    /**
     * Called by {@link OverlayManager} when a pointer-down lands outside this overlay. Popups use it
     * to dismiss on a blank click without a full-screen transparent container (P7-4).
     */
    boolean pointerDownOutside(float x, float y) {
        return false;
    }

    public boolean keyPressed(int key, int modifiers) {
        return false;
    }

    public boolean charTyped(int codepoint) {
        return false;
    }

    public boolean wheel(int delta) {
        return false;
    }

    public void markDirty() {
        layout.markDirty();
    }

    public void setOverlayManager(OverlayManager overlayManager) {
        this.overlayManager = overlayManager;
        for (OreWidget child : children) {
            child.setOverlayManager(overlayManager);
        }
    }

    public OverlayManager overlayManager() {
        return overlayManager;
    }

    protected int color(ColorRole role) {
        return context.theme().color(role);
    }

    protected void fill(IRenderContext ctx, ColorRole role, float x, float y, float width, float height) {
        if (width <= 0f || height <= 0f) {
            return;
        }
        scratch.set(x, y, width, height);
        ctx.submitPixelRect(scratch, color(role));
    }

    protected void fillRounded(IRenderContext ctx, ColorRole role, float x, float y,
                               float width, float height, float radius) {
        if (width <= 0f || height <= 0f) {
            return;
        }
        scratch.set(x, y, width, height);
        ctx.submitSdfRect(scratch, color(role), radius, 0f);
    }

    protected void outline(IRenderContext ctx, ColorRole role, float x, float y,
                           float width, float height, float thickness) {
        fill(ctx, role, x, y, width, thickness);
        fill(ctx, role, x, y + height - thickness, width, thickness);
        fill(ctx, role, x, y + thickness, thickness, height - thickness * Border.THICK.value());
        fill(ctx, role, x + width - thickness, y + thickness, thickness, height - thickness * Border.THICK.value());
    }

    protected void icon(IRenderContext ctx, IconKey key, float x, float y, int size, ColorRole role) {
        if (key == null || size <= 0) {
            return;
        }
        IconSpec spec = IconRegistry.require(key);
        int argb = color(role);
        if (size < spec.grid()) {
            drawIconDownsampled(ctx, spec, x, y, size, argb);
        } else {
            drawIconScaled(ctx, spec, x, y, size, argb);
        }
    }

    /**
     * Integer-multiple upscale: one rect per horizontal run, so 8/16/32 grids scale without
     * non-integer cell widths (P28).
     */
    private void drawIconScaled(IRenderContext ctx, IconSpec spec, float x, float y, int size,
                                int argb) {
        int grid = spec.grid();
        int cell = size / grid;
        float iconSize = (float) cell * grid;
        float originX = Math.round(x + (size - iconSize) * 0.5f);
        float originY = Math.round(y + (size - iconSize) * 0.5f);
        for (int row = 0; row < grid; row++) {
            int bits = spec.row(row);
            if (bits == 0) {
                continue;
            }
            int col = 0;
            while (col < grid) {
                if (((bits >> (grid - 1 - col)) & 1) == 0) {
                    col++;
                    continue;
                }
                int start = col;
                while (col < grid && ((bits >> (grid - 1 - col)) & 1) == 1) {
                    col++;
                }
                scratch.set(originX + start * cell, originY + row * cell,
                        (col - start) * cell, cell);
                ctx.submitPixelRect(scratch, argb);
            }
        }
    }

    /**
     * Nearest-neighbour downsample for display sizes smaller than the grid (P28).
     */
    private void drawIconDownsampled(IRenderContext ctx, IconSpec spec, float x, float y,
                                     int size, int argb) {
        int grid = spec.grid();
        float originX = Math.round(x);
        float originY = Math.round(y);
        for (int py = 0; py < size; py++) {
            int sourceRow = py * grid / size;
            int bits = spec.row(sourceRow);
            for (int px = 0; px < size; px++) {
                int sourceCol = px * grid / size;
                if (((bits >> (grid - 1 - sourceCol)) & 1) != 0) {
                    scratch.set(originX + px, originY + py, 1f, 1f);
                    ctx.submitPixelRect(scratch, argb);
                }
            }
        }
    }

    protected void text(IRenderContext ctx, IText text, float x, float y, TypeRole role, ColorRole color) {
        ctx.submitText(text, x, y, role, color);
    }

    protected void textClipped(IRenderContext ctx, IText text, float x, float y, TypeRole role,
                               ColorRole color, Rect2f clip) {
        ctx.submitTextClipped(text, x, y, role, color, clip);
    }

    /**
     * Returns the renderer y (line top) that places the measured ink box at the vertical center
     * of {@code [top, top + height]}.
     */
    protected float textCenterY(float top, float height, TextMetrics metrics) {
        int inkHeight = metrics.inkHeight();
        if (inkHeight <= 0) {
            return Math.round(top + (height - metrics.glyphHeight()) * 0.5f);
        }
        float inkTop = top + (height - inkHeight) * 0.5f;
        return Math.round(inkTop) - metrics.inkTop();
    }

    /**
     * Runs a business-side {@link OreCustomRender} through the restricted view; the render context
     * itself is never handed to business code.
     */
    protected void customRender(IRenderContext ctx, OreCustomRender render) {
        if (render == null) {
            return;
        }
        if (customView == null) {
            customView = new RenderView();
        }
        customView.bind(ctx);
        render.render(customView);
    }

    private final class RenderView implements CustomRenderContext {

        private IRenderContext ctx;

        private void bind(IRenderContext context) {
            this.ctx = context;
        }

        @Override
        public Rect2f bounds() {
            return OreWidget.this.bounds();
        }

        @Override
        public int color(ColorRole role) {
            return OreWidget.this.color(role);
        }

        @Override
        public float space(Space space) {
            return context.theme().space(space);
        }

        @Override
        public float size(SizeToken token) {
            return context.theme().size(token);
        }

        @Override
        public float radius(Radius radius) {
            return context.theme().radius(radius);
        }

        @Override
        public void rect(Rect2f rect, ColorRole role) {
            fill(ctx, role, rect.x(), rect.y(), rect.width(), rect.height());
        }

        @Override
        public void roundedRect(Rect2f rect, ColorRole role, Radius radius) {
            fillRounded(ctx, role, rect.x(), rect.y(), rect.width(), rect.height(), radius.value());
        }

        @Override
        public void outline(Rect2f rect, ColorRole role, Border thickness) {
            OreWidget.this.outline(ctx, role, rect.x(), rect.y(), rect.width(), rect.height(),
                    thickness.value());
        }

        @Override
        public void text(Rect2f box, IText text, TypeRole role, ColorRole color) {
            TextMetrics metrics = context.textMeasurer().measure(text, role, box.width());
            float y = textCenterY(box.y(), box.height(), metrics);
            OreWidget.this.text(ctx, text, box.x(), y, role, color);
        }

        @Override
        public void icon(Rect2f box, IconKey key, ColorRole role) {
            int size = (int) Math.min(box.width(), box.height());
            OreWidget.this.icon(ctx, key, box.x(), box.y(), size, role);
        }

    }
}