package dev.hiore.adapter262;

import dev.hiore.components.platform.IInputSink;
import dev.hiore.components.platform.IRenderContext;
import dev.hiore.components.platform.IScreenHost;
import dev.hiore.components.platform.ITextSource;
import dev.hiore.theme.OreTheme;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class OreFabricScreenHost implements IScreenHost {
    private static final Logger LOG = LoggerFactory.getLogger("hiore-adapter");
    private static final Set<OreFabricScreenHost> HOSTS = new HashSet<>();

    static {
        ScreenEvents.BEFORE_INIT.register((client, screen, width, height) -> {
            for (OreFabricScreenHost host : List.copyOf(HOSTS)) {
                if (host.screen == screen) {
                    host.pendingRebind = true;
                }
            }
        });
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            for (OreFabricScreenHost host : List.copyOf(HOSTS)) {
                if (host.screen == screen && host.attached && host.pendingRebind) {
                    host.pendingRebind = false;
                    host.bindScreenEvents();
                    LOG.info("[hiore] screen host rebound after resize {}x{}", width, height);
                }
            }
        });
    }

    private final Screen screen;
    private final OreTheme theme;
    private final ITextSource textSource;
    private final RenderCallback callback;
    private final IInputSink inputSink;
    private final Fabric26GameObjectRenderer gameObjectRenderer;
    private final PassivePointerTracker pointerTracker = new PassivePointerTracker();
    private Fabric26InputBridge inputBridge;
    private int preferredGuiScale;
    private boolean attached;
    private boolean pendingRebind;

    public OreFabricScreenHost(Screen screen, OreTheme theme, ITextSource textSource,
                               RenderCallback callback, IInputSink inputSink,
                               Fabric26GameObjectRenderer gameObjectRenderer) {
        this.screen = screen;
        this.theme = theme;
        this.textSource = textSource;
        this.callback = callback;
        this.inputSink = inputSink;
        this.gameObjectRenderer = gameObjectRenderer;
    }

    @Override
    public void attach() {
        if (attached) {
            return;
        }
        Fabric26Pipelines.initialize();
        bindScreenEvents();
        HOSTS.add(this);
        attached = true;
        LOG.info("[hiore] screen host attached to {}", screen.getClass().getSimpleName());
    }

    private void bindScreenEvents() {
        ScreenEvents.afterBackground(screen).register((s, extractor, mouseX, mouseY, tickDelta) ->
                render(extractor, RenderLayer.BACKGROUND, tickDelta, mouseX, mouseY));
        ScreenEvents.afterForeground(screen).register((s, extractor, mouseX, mouseY, tickDelta) ->
                render(extractor, RenderLayer.FOREGROUND, tickDelta, mouseX, mouseY));
        if (inputBridge != null) {
            inputBridge.stop();
        }
        pointerTracker.reset();
        inputBridge = new Fabric26InputBridge(screen, inputSink, preferredGuiScale);
    }

    /**
     * Pins this screen's GUI scale without touching the process-wide {@link OreGuiScale#setOverride}
     * (issue 3). {@code 0} follows the vanilla/global scale; can be called before or after
     * {@link #attach()} because the input bridge updates its conversion immediately.
     */
    public void setPreferredGuiScale(int scale) {
        if (scale < OreGuiScale.SYNC) {
            throw new IllegalArgumentException("preferredGuiScale must be >= 0");
        }
        preferredGuiScale = scale;
        if (inputBridge != null) {
            inputBridge.setGuiScale(scale);
        }
    }

    @Override
    public void detach() {
        attached = false;
        pendingRebind = false;
        HOSTS.remove(this);
        if (inputBridge != null) {
            inputBridge.stop();
        }
        LOG.info("[hiore] screen host detached");
    }

    @Override
    public boolean isAttached() {
        return attached;
    }

    private void render(GuiGraphicsExtractor extractor, RenderLayer layer, float tickDelta,
                        int mouseX, int mouseY) {
        if (!attached) {
            return;
        }
        Fabric26RenderContext context = new Fabric26RenderContext(extractor, theme, textSource,
                gameObjectRenderer);
        context.setPartialTick(tickDelta);

        int previousScale = OreGuiScale.pushScope(preferredGuiScale);
        try {
            if (layer == RenderLayer.BACKGROUND) {
                dispatchPassivePointer(mouseX, mouseY);
            }
            context.begin();
            callback.render(context, layer, tickDelta);
        } catch (Throwable throwable) {
            LOG.error("[hiore] render callback failed", throwable);
        } finally {
            try {
                context.end();
            } finally {
                OreGuiScale.popScope(previousScale);
            }
        }
    }

    /**
     * Keeps hover state in sync while no button is held. Vanilla only reports drag moves, so
     * without this the last hovered widget stays highlighted after the pointer leaves (issue 19).
     */
    private void dispatchPassivePointer(int mouseX, int mouseY) {
        Fabric26InputBridge bridge = inputBridge;
        if (bridge == null) {
            return;
        }
        boolean refresh = bridge.consumePointerRefresh();
        if (pointerTracker.shouldDispatch(mouseX, mouseY, bridge.isPointerDown(), refresh)) {
            bridge.forwardPointerMove(mouseX, mouseY);
        }
    }

    public enum RenderLayer {
        BACKGROUND,
        FOREGROUND
    }

    @FunctionalInterface
    public interface RenderCallback {
        void render(IRenderContext context, RenderLayer layer, float tickDelta);
    }
}