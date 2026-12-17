package dev.hiore.adapter262;

import dev.hiore.components.platform.IGameObjectRenderer;
import dev.hiore.components.platform.IModelPreviewHandle;
import dev.hiore.core.geom.Rect2f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public final class Fabric26GameObjectRenderer implements IGameObjectRenderer {
    private static final Logger LOG = LoggerFactory.getLogger("hiore-adapter");
    // Unsupported handles (e.g. showcase preview handles) are reported once per concrete type;
    // warning on every frame for every slot flooded the log and allocated strings on the render
    // thread (issue 13, page 7).
    private static final Set<Class<?>> WARNED_ITEMS = ConcurrentHashMap.newKeySet();
    private static final Set<Class<?>> WARNED_FLUIDS = ConcurrentHashMap.newKeySet();
    private static final Class<?> NULL_HANDLE = Void.class;
    private static final float UNIT_SCALE = 1f;
    private static final float GUI_ENTITY_SCALE = 30f;
    private static final float PI = (float) Math.PI;
    private static final float DEG_TO_RAD = (float) Math.PI / 180f;
    private static final AtomicBoolean MODEL_FAILURE_LOGGED = new AtomicBoolean();

    private final Vector3f origin = new Vector3f();
    private final Quaternionf rotation = new Quaternionf();
    private final Quaternionf pitchRotation = new Quaternionf();
    private final Rect2f fitRect = new Rect2f();
    private GuiGraphicsExtractor extractor;
    private IModelPreviewRenderer modelPreviewRenderer;
    private float partialTick;
    private float fitOffsetX;
    private float fitOffsetY;
    private float fitScale = 1f;

    void setModelPreviewRenderer(IModelPreviewRenderer renderer) {
        this.modelPreviewRenderer = renderer;
    }

    /**
     * Syncs the current frame's fit transform (E2). {@code submitModel}/{@code submitEntity} map
     * their HiOre-local rects into HiOre viewport space before converting to MC GUI coordinates;
     * {@code submitItem} relies on the pose (which already carries the transform) and must not be
     * double-scaled.
     */
    void setFitTransform(float offsetX, float offsetY, float fitScale) {
        this.fitOffsetX = offsetX;
        this.fitOffsetY = offsetY;
        this.fitScale = fitScale;
    }

    private Rect2f mapFit(Rect2f rect) {
        return mapFit(rect, fitOffsetX, fitOffsetY, fitScale, fitRect);
    }

    /**
     * Maps a HiOre-local rect into HiOre viewport space using the fit transform. Identity transform
     * returns the source rect untouched (so {@link #submitItem}, which relies on the pose, and the
     * no-fit path pay no allocation). Package-private for unit testing.
     */
    static Rect2f mapFit(Rect2f rect, float offsetX, float offsetY, float scale, Rect2f out) {
        if (scale == 1f && offsetX == 0f && offsetY == 0f) {
            return rect;
        }
        out.set(offsetX + rect.x() * scale, offsetY + rect.y() * scale,
                rect.width() * scale, rect.height() * scale);
        return out;
    }

    void bind(GuiGraphicsExtractor extractor, float partialTick) {
        this.extractor = extractor;
        this.partialTick = partialTick;
    }

    void unbind() {
        this.extractor = null;
        this.partialTick = 0f;
    }

    @Override
    public void submitItem(IItemHandle handle, Rect2f rect, float scale) {
        if (!(handle instanceof Fabric26ItemHandle item)) {
            warnUnsupported(WARNED_ITEMS, handle, "item");
            return;
        }
        GuiGraphicsExtractor target = requireExtractor();
        drawItem(target.pose(), rect, scale, target, item.stack());
    }

    static void drawItem(Matrix3x2fStack pose, Rect2f rect, float scale,
                         GuiGraphicsExtractor target, ItemStack item) {
        pose.pushMatrix();
        try {
            pose.translate(rect.x(), rect.y());
            if (scale != UNIT_SCALE) {
                pose.scale(scale, scale);
            }
            target.item(item, 0, 0);
        } finally {
            pose.popMatrix();
        }
    }

    @Override
    public void submitFluid(IFluidHandle handle, Rect2f rect) {
        if (!(handle instanceof Fabric26FluidHandle fluid)) {
            warnUnsupported(WARNED_FLUIDS, handle, "fluid");
            return;
        }
        requireExtractor().blitSprite(RenderPipelines.GUI_TEXTURED, fluid.sprite(),
                Math.round(rect.x()), Math.round(rect.y()),
                Math.round(rect.width()), Math.round(rect.height()));
    }

    @Override
    public void submitEntity(IEntityHandle handle, Rect2f rect, float yaw, float pitch) {
        if (!(handle instanceof Fabric26EntityHandle entityHandle)) {
            LOG.warn("[hiore] unsupported entity handle: {}",
                    handle == null ? "null" : handle.getClass().getName());
            return;
        }
        if (rect.width() < 1f || rect.height() < 1f) {
            return;
        }
        GuiGraphicsExtractor target = requireExtractor();
        Entity entity = entityHandle.entity();
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        EntityRenderer<? super Entity, ?> renderer = dispatcher.getRenderer(entity);
        EntityRenderState state = renderer.createRenderState(entity, 1f);
        state.shadowPieces.clear();
        state.outlineColor = 0;
        state.nameTag = null;
        state.scoreText = null;
        state.leashStates = null;
        state.passengerOffset = null;
        state.lightCoords = LightCoordsUtil.FULL_BRIGHT;

        if (state instanceof LivingEntityRenderState living) {
            float bodyRotation = 180f - yaw * 20f;
            living.bodyRot = bodyRotation;
            living.yRot = 0f;
            living.xRot = -pitch * 20f;
            float modelScale = living.scale > 0f ? living.scale : 1f;
            living.boundingBoxWidth /= modelScale;
            living.boundingBoxHeight /= modelScale;
            living.eyeHeight /= modelScale;
            living.scale = 1f;
        }

        origin.set(0f, state.boundingBoxHeight * 0.5f, 0f);
        pitchRotation.identity().rotateX(pitch * 20f * DEG_TO_RAD);
        rotation.identity().rotateZ(PI).mul(pitchRotation);
        Rect2f mapped = mapFit(rect);
        float oreScale = OreGuiScale.renderScale();
        int left = Math.round(mapped.x() * oreScale);
        int top = Math.round(mapped.y() * oreScale);
        int right = left + Math.round(mapped.width() * oreScale);
        int bottom = top + Math.round(mapped.height() * oreScale);
        target.entity(state, GUI_ENTITY_SCALE, origin, rotation, pitchRotation,
                left, top, right, bottom);
    }

    @Override
    public void submitModel(IModelPreviewHandle handle, Rect2f rect, float yaw, float pitch,
                            float zoom, boolean orthographic) {
        if (modelPreviewRenderer == null || extractor == null || handle == null) {
            return;
        }
        if (rect.width() < 1f || rect.height() < 1f) {
            return;
        }
        Rect2f mapped = mapFit(rect);
        dispatch(modelPreviewRenderer, extractor, handle, mapped, yaw, pitch, zoom, orthographic,
                partialTick);
    }

    static void dispatch(IModelPreviewRenderer renderer, GuiGraphicsExtractor extractor,
                         IModelPreviewHandle handle, Rect2f rect, float yaw, float pitch, float zoom,
                         boolean orthographic, float partialTick) {
        try {
            renderer.submit(handle, extractor, rect, yaw, pitch, zoom, orthographic, partialTick);
        } catch (Throwable throwable) {
            if (MODEL_FAILURE_LOGGED.compareAndSet(false, true)) {
                LOG.error("[hiore] model preview renderer failed", throwable);
            }
        }
    }

    private static void warnUnsupported(Set<Class<?>> warned, Object handle, String kind) {
        Class<?> type = handle == null ? NULL_HANDLE : handle.getClass();
        if (warned.add(type)) {
            LOG.warn("[hiore] unsupported {} handle: {}", kind,
                    handle == null ? "null" : type.getName());
        }
    }

    private GuiGraphicsExtractor requireExtractor() {
        if (extractor == null) {
            throw new IllegalStateException("game object renderer is not bound to a render pass");
        }
        return extractor;
    }
}