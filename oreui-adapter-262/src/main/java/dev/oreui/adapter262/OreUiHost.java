package dev.oreui.adapter262;

import dev.oreui.components.ComponentContext;
import dev.oreui.components.ComponentTree;
import dev.oreui.components.platform.ITimeSource;
import dev.oreui.components.scene.SceneInstance;
import dev.oreui.components.scene.SceneModel;
import dev.oreui.theme.OreTheme;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screens.Screen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * One-call host for a {@link SceneModel} (P26-2 / ADR-26). It wires the platform implementations,
 * centres the scene, drives layout/update before extract, dispatches input to the component tree and
 * detaches itself when the screen is removed. Both the per-frame tick and the remove hook are
 * re-bound by the global {@code BEFORE_INIT/AFTER_INIT} listeners because Fabric rebuilds the
 * screen event instances on every resize (R17/R22).
 */
public final class OreUiHost {
    private static final Logger LOG = LoggerFactory.getLogger("oreui-adapter");
    private static final HostTable<Screen, OreUiHost> MOUNTED = new HostTable<>();

    static {
        ScreenEvents.BEFORE_INIT.register((client, screen, width, height) -> {
            for (OreUiHost host : MOUNTED.snapshot()) {
                if (host.screen == screen) {
                    host.onBeforeInit();
                }
            }
        });
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            for (OreUiHost host : MOUNTED.snapshot()) {
                if (host.screen == screen && host.onAfterInit()) {
                    host.tick();
                    LOG.info("[oreui] scene host rebound after resize {}x{}", width, height);
                }
            }
        });
    }

    private final Screen screen;
    private final SceneInstance scene;
    private final OreFabricScreenHost fabricHost;
    private final float sceneWidth;
    private final float sceneHeight;
    private final SceneTickDriver driver;
    private final HostLifecycle lifecycle = new HostLifecycle();
    private final ScreenHookBinding hooks = new ScreenHookBinding();

    private OreUiHost(Screen screen, SceneInstance scene, OreFabricScreenHost fabricHost,
                      float sceneWidth, float sceneHeight, ITimeSource timeSource) {
        this.screen = screen;
        this.scene = scene;
        this.fabricHost = fabricHost;
        this.sceneWidth = sceneWidth;
        this.sceneHeight = sceneHeight;
        this.driver = new SceneTickDriver(timeSource, scene::layout, scene::update);
    }

    public static OreUiHost mount(Screen screen, SceneModel scene) {
        return mount(screen, scene, scene.theme());
    }

    public static OreUiHost mount(Screen screen, SceneModel scene, OreTheme theme) {
        if (screen == null) {
            throw new NullPointerException("screen");
        }
        if (scene == null) {
            throw new NullPointerException("scene");
        }
        OreUiHost existing = MOUNTED.find(screen);
        if (existing != null) {
            existing.bindScreenHooks();
            LOG.warn("[oreui] scene already mounted on {}, reusing existing host",
                    screen.getClass().getSimpleName());
            return existing;
        }
        Fabric26TextSource textSource = new Fabric26TextSource();
        Fabric26TextMeasurer measurer = new Fabric26TextMeasurer(textSource, theme);
        Fabric26GameObjectRenderer gameObjects = new Fabric26GameObjectRenderer();
        Fabric26TimeSource timeSource = new Fabric26TimeSource();
        ComponentContext context = new ComponentContext(theme, textSource, measurer,
                new Fabric26Clipboard(), new Fabric26SoundBridge(), new Fabric26KeybindBridge(),
                timeSource, gameObjects)
                .setResourceProvider(new Fabric26ResourceProvider(theme));
        SceneInstance instance = scene.instantiate(context);
        ComponentTree tree = instance.tree();
        OreFabricScreenHost fabricHost = new OreFabricScreenHost(screen, theme, textSource,
                (ctx, layer, tickDelta) -> {
                    if (layer == OreFabricScreenHost.RenderLayer.FOREGROUND) {
                        tree.renderBackground(ctx);
                        tree.renderForeground(ctx);
                    }
                }, event -> tree.dispatch(event), gameObjects);
        OreUiHost host = new OreUiHost(screen, instance, fabricHost,
                scene.width(), scene.height(), timeSource);
        MOUNTED.addIfAbsent(screen, host);
        host.lifecycle.mount();
        host.bindScreenHooks();
        fabricHost.attach();
        host.tick();
        LOG.info("[oreui] scene mounted on {}", screen.getClass().getSimpleName());
        return host;
    }

    public SceneInstance scene() {
        return scene;
    }

    public boolean isMounted() {
        return lifecycle.isMounted();
    }

    public void unmount() {
        if (!lifecycle.isMounted()) {
            return;
        }
        lifecycle.detach();
        hooks.invalidate();
        MOUNTED.remove(screen, this);
        fabricHost.detach();
        LOG.info("[oreui] scene unmounted from {}", screen.getClass().getSimpleName());
    }

    private void onBeforeInit() {
        if (lifecycle.beforeInit()) {
            hooks.invalidate();
        }
    }

    private boolean onAfterInit() {
        if (!lifecycle.takeRebind()) {
            return false;
        }
        bindScreenHooks();
        return true;
    }

    private void bindScreenHooks() {
        if (!lifecycle.isMounted()) {
            return;
        }
        hooks.bind(
                () -> ScreenEvents.beforeExtract(screen).register(
                        (s, extractor, mouseX, mouseY, tickDelta) -> tick()),
                () -> ScreenEvents.remove(screen).register(s -> unmount()));
    }

    private void tick() {
        if (!lifecycle.isMounted()) {
            return;
        }
        driver.tick(OreGuiScale.width(), OreGuiScale.height(), sceneWidth, sceneHeight);
    }
}