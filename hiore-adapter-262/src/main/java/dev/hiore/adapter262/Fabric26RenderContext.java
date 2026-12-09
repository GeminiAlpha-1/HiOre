package dev.hiore.adapter262;

import dev.hiore.components.platform.IRenderContext;
import dev.hiore.components.platform.IText;
import dev.hiore.components.platform.ITextSource;
import dev.hiore.core.color.ColorMath;
import dev.hiore.core.geom.Rect2f;
import dev.hiore.core.text.TextGeometry;
import dev.hiore.theme.ColorRole;
import dev.hiore.theme.OreTheme;
import dev.hiore.theme.TypeRole;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public final class Fabric26RenderContext implements IRenderContext {
    private static final Logger LOG = LoggerFactory.getLogger("hiore-adapter");
    private static final AtomicBoolean SDF_LOGGED = new AtomicBoolean();
    private static final Set<String> WARNED_TEXTURES = ConcurrentHashMap.newKeySet();

    private final GuiGraphicsExtractor extractor;
    private final OreTheme theme;
    private final ITextSource textSource;
    private final Rect2f[] clips = new Rect2f[9];
    private final RenderStack stack = new RenderStack();
    private final Fabric26GameObjectRenderer gameObjectRenderer;
    private boolean begun;
    private float partialTick;

    public Fabric26RenderContext(GuiGraphicsExtractor extractor, OreTheme theme, ITextSource textSource,
                                 Fabric26GameObjectRenderer gameObjectRenderer) {
        this.extractor = extractor;
        this.theme = theme;
        this.textSource = textSource;
        this.gameObjectRenderer = gameObjectRenderer;
        for (int i = 0; i < clips.length; i++) {
            clips[i] = new Rect2f();
        }
    }

    void setPartialTick(float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void begin() {
        if (begun) {
            throw new IllegalStateException("render context already begun");
        }
        begun = true;
        stack.begin();
        if (gameObjectRenderer != null) {
            gameObjectRenderer.bind(extractor, partialTick);
        }
        extractor.pose().pushMatrix();
        float oreScale = OreGuiScale.renderScale();
        if (oreScale != 1f) {
            extractor.pose().scale(oreScale, oreScale);
        }
    }

    @Override
    public void end() {
        if (!begun) {
            return;
        }
        while (stack.transformDepth() > 1) {
            extractor.pose().popMatrix();
            stack.popTransform();
        }
        if (stack.transformDepth() == 1) {
            extractor.pose().popMatrix();
        }
        if (stack.clipDepth() > 0) {
            extractor.disableScissor();
        }
        stack.end();
        if (gameObjectRenderer != null) {
            gameObjectRenderer.unbind();
        }
        begun = false;
    }

    @Override
    public void submitPixelRect(Rect2f rect, int argb) {
        requireBegun();
        extractor.fill(Math.round(rect.x()), Math.round(rect.y()),
                Math.round(rect.right()), Math.round(rect.bottom()), applyOpacity(argb));
    }

    @Override
    public void submitSdfRect(Rect2f rect, int argb, float radius, float border) {
        requireBegun();
        GuiRenderState state = OreGuiRenderState.state(extractor);
        if (state == null) {
            throw new IllegalStateException("GuiRenderState access unavailable");
        }
        state.addGuiElement(new SdfRectState(Fabric26Pipelines.SDF, new Matrix3x2f(extractor.pose()),
                rect.x(), rect.y(), rect.right(), rect.bottom(), applyOpacity(argb),
                Math.round(radius), Math.round(border), currentScissor()));
        if (SDF_LOGGED.compareAndSet(false, true)) {
            LOG.info("[hiore] sdf submit accepted");
        }
    }

    @Override
    public void submitText(IText text, float x, float y, TypeRole role, ColorRole color) {
        submitText(text, x, y, role, color, false);
    }

    @Override
    public void submitText(IText text, float x, float y, TypeRole role, ColorRole color, boolean shadow) {
        requireBegun();
        String resolved = textSource.resolve(text);
        try {
            var font = FontRole.useDisplay(role, resolved) ? MinecraftFonts.display() : MinecraftFonts.body();
            extractor.text(font, resolved, Math.round(x), Math.round(y),
                    applyOpacity(theme.color(color)), shadow);
        } catch (IllegalStateException exception) {
            // Font providers are being reloaded; skip this frame instead of crashing.
        }
    }

    @Override
    public void submitTextArgb(IText text, float x, float y, TypeRole role, int argb) {
        requireBegun();
        String resolved = textSource.resolve(text);
        try {
            var font = FontRole.useDisplay(role, resolved) ? MinecraftFonts.display() : MinecraftFonts.body();
            extractor.text(font, resolved, Math.round(x), Math.round(y), applyOpacity(argb), false);
        } catch (IllegalStateException exception) {
            // Font providers are being reloaded; skip this frame instead of crashing.
        }
    }

    @Override
    public void submitTexture(String textureId, Rect2f rect, int tintArgb) {
        requireBegun();
        if (textureId == null || rect == null || rect.width() <= 0f || rect.height() <= 0f) {
            return;
        }
        Identifier id = Identifier.tryParse(textureId);
        if (id == null) {
            warnTexture(textureId);
            return;
        }
        try {
            int x = Math.round(rect.x());
            int y = Math.round(rect.y());
            int w = Math.max(1, Math.round(rect.width()));
            int h = Math.max(1, Math.round(rect.height()));
            // Sampling the full 0..1 UV range (texW/texH == dest size) stretches the whole texture
            // into rect without needing the real pixel dimensions; pose carries the fit transform.
            extractor.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0f, 0f, w, h, w, h,
                    applyOpacity(tintArgb));
        } catch (RuntimeException exception) {
            warnTexture(textureId);
        }
    }

    private static void warnTexture(String textureId) {
        if (WARNED_TEXTURES.add(textureId)) {
            LOG.warn("[hiore] missing/invalid texture, skipping: {}", textureId);
        }
    }

    @Override
    public void submitTextClipped(IText text, float x, float y, TypeRole role, ColorRole color,
                                  Rect2f clip) {
        requireBegun();
        if (clip == null || clip.isEmpty()) {
            return;
        }
        try {
            String resolved = textSource.resolve(text);
            var font = FontRole.useDisplay(role, resolved) ? MinecraftFonts.display() : MinecraftFonts.body();
            if (y + font.lineHeight <= clip.y() || y >= clip.bottom()) {
                return;
            }
            float maxWidth = clip.right() - Math.max(x, clip.x());
            if (maxWidth <= 0f) {
                return;
            }
            String clipped = font.width(resolved) <= maxWidth ? resolved
                    : TextGeometry.clipToWidth(resolved, maxWidth, value -> font.width(value.toString()));
            if (clipped.isEmpty()) {
                return;
            }
            extractor.text(font, clipped, Math.round(Math.max(x, clip.x())), Math.round(y),
                    applyOpacity(theme.color(color)), false);
        } catch (IllegalStateException exception) {
            // Font providers are being reloaded; skip this frame instead of crashing.
        }
    }

    @Override
    public void pushClip(Rect2f rect) {
        requireBegun();
        stack.pushClip();
        int depth = stack.clipDepth();
        if (depth == 1) {
            // The viewport boundary must be expressed in the current local (draw) coordinate space.
            // Under FitPolicy.CONTAIN the pose carries translate+scale, so using the raw logical size
            // clipped away base-canvas content outside it (e.g. base 800x450 in a 480x270 viewport).
            // Invert the current pose and map the full screen rectangle back into local coordinates.
            resetViewportClip();
        }
        Rect2f current = clips[depth - 1];
        Rect2f next = clips[depth];
        next.set(current);
        if (!next.intersect(rect)) {
            next.set(0f, 0f, 0f, 0f);
        }
        enable(next);
    }

    @Override
    public void popClip() {
        requireBegun();
        stack.popClip();
        int depth = stack.clipDepth();
        if (depth == 0) {
            extractor.disableScissor();
        } else {
            enable(clips[depth]);
        }
    }

    @Override
    public void pushTransform(float translateX, float translateY, float scale) {
        requireBegun();
        extractor.pose().pushMatrix();
        extractor.pose().translate(translateX, translateY);
        extractor.pose().scale(scale, scale);
        stack.pushTransform();
    }

    @Override
    public void popTransform() {
        requireBegun();
        stack.popTransform();
        extractor.pose().popMatrix();
    }

    @Override
    public void pushOpacity(float alpha) {
        requireBegun();
        stack.pushOpacity(alpha);
    }

    @Override
    public void popOpacity() {
        requireBegun();
        stack.popOpacity();
    }

    private void requireBegun() {
        if (!begun) {
            throw new IllegalStateException("render context not begun");
        }
    }

    private void enable(Rect2f rect) {
        // Scissor rectangles are expressed in the same logical coordinate space as fill/text.
        // GuiGraphicsExtractor#enableScissor already transforms the rectangle by the current pose,
        // and begin() applies the HiOre render scale to that pose. Pre-multiplying by renderScale
        // therefore double-scaled the clip rectangle; whenever renderScale != 1 (HiOre override
        // differs from the vanilla window scale, e.g. after maximising the window) the clip shrank
        // quadratically and scrolled/virtualised content was clipped away.
        extractor.enableScissor(Math.round(rect.x()), Math.round(rect.y()),
                Math.round(rect.right()), Math.round(rect.bottom()));
    }

    private void resetViewportClip() {
        localViewport(new Matrix3x2f(extractor.pose()), OreGuiScale.width(), OreGuiScale.height(),
                OreGuiScale.renderScale(), clips[0]);
    }

    /**
     * Maps the physical viewport rectangle back into the current local (draw) coordinate space by
     * inverting {@code pose}. Package-private + static so the CONTAIN clip math is unit-testable
     * without a live Minecraft render pipeline.
     */
    static void localViewport(Matrix3x2f pose, float logicalWidth, float logicalHeight,
                              float renderScale, Rect2f out) {
        Matrix3x2f inverse = new Matrix3x2f(pose).invert();
        Vector2f topLeft = inverse.transformPosition(0f, 0f, new Vector2f());
        Vector2f bottomRight = inverse.transformPosition(logicalWidth * renderScale,
                logicalHeight * renderScale, new Vector2f());
        float minX = Math.min(topLeft.x, bottomRight.x);
        float minY = Math.min(topLeft.y, bottomRight.y);
        out.set(minX, minY, Math.abs(bottomRight.x - topLeft.x), Math.abs(bottomRight.y - topLeft.y));
    }

    private ScreenRectangle currentScissor() {
        int depth = stack.clipDepth();
        if (depth == 0) {
            return null;
        }
        return scissorOf(new Matrix3x2f(extractor.pose()), clips[depth]);
    }

    /**
     * Transforms the clip rect's top-left/bottom-right points by the current pose into vanilla GUI
     * (screen) space so SDF rectangles scissor at the right place under CONTAIN (E2).
     */
    static ScreenRectangle scissorOf(Matrix3x2f pose, Rect2f clip) {
        Vector2f topLeft = pose.transformPosition(clip.x(), clip.y(), new Vector2f());
        Vector2f bottomRight = pose.transformPosition(clip.right(), clip.bottom(), new Vector2f());
        int x = Math.round(Math.min(topLeft.x, bottomRight.x));
        int y = Math.round(Math.min(topLeft.y, bottomRight.y));
        int width = Math.round(Math.abs(bottomRight.x - topLeft.x));
        int height = Math.round(Math.abs(bottomRight.y - topLeft.y));
        return new ScreenRectangle(x, y, width, height);
    }

    private int applyOpacity(int argb) {
        int sourceAlpha = (argb >>> 24) & 0xFF;
        int alpha = Math.round(sourceAlpha * stack.opacity());
        return ColorMath.withAlpha(argb, alpha);
    }

}