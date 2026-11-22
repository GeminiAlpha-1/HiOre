package dev.oreui.adapter262;

import dev.oreui.components.ComponentContext;
import dev.oreui.components.ComponentTree;
import dev.oreui.components.scene.SceneInstance;
import dev.oreui.components.scene.SceneModel;
import dev.oreui.core.geom.Rect2f;
import dev.oreui.theme.OreTheme;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screens.Screen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * One-call host for a {@link SceneModel} (P26-2 / ADR-26). It wires the platform implementations,
 * centres the scene, drives layout/update before extract, dispatches input to the component tree and
 * detaches itself when the screen is removed.
 */
public final class OreUiHost {
    private static final Logger LOG = LoggerFactory.getLogger("oreui-adapter");
    private static final float FRAME_SECONDS = 1f / 20f;

    private final Screen screen;
    private final SceneInstance scene;
    private final OreFabricScreenHost fabricHost;
    private final float sceneWidth;
    private final float sceneHeight;
    private final Rect2f viewport = new Rect2f();
    private boolean mounted = true;

    private OreUiHost(Screen screen, SceneInstance scene, OreFabricScreenHost fabricHost,
                      float sceneWidth, float sceneHeight) {
        this.screen = screen;
        this.scene = scene;
        this.fabricHost = fabricHost;
        this.sceneWidth = sceneWidth;
        this.sceneHeight = sceneHeight;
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
        Fabric26TextSource textSource = new Fabric26TextSource();
        Fabric26TextMeasurer measurer = new Fabric26TextMeasurer(textSource, theme);
        Fabric26GameObjectRenderer gameObjects = new Fabric26GameObjectRenderer();
        ComponentContext context = new ComponentContext(theme, textSource, measurer,
                new Fabric26Clipboard(), new Fabric26SoundBridge(), new Fabric26KeybindBridge(),
                new Fabric26TimeSource(), gameObjects)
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
                scene.width(), scene.height());
        ScreenEvents.beforeExtract(screen).register(
                (s, extractor, mouseX, mouseY, tickDelta) -> host.tick());
        ScreenEvents.remove(screen).register(s -> host.unmount());
        fabricHost.attach();
        host.tick();
        LOG.info("[oreui] scene mounted on {}", screen.getClass().getSimpleName());
        return host;
    }

    public SceneInstance scene() {
        return scene;
    }

    public boolean isMounted() {
        return mounted;
    }

    public void unmount() {
        if (!mounted) {
            return;
        }
        mounted = false;
        fabricHost.detach();
        LOG.info("[oreui] scene unmounted from {}", screen.getClass().getSimpleName());
    }

    private void tick() {
        if (!mounted) {
            return;
        }
        float x = (OreGuiScale.width() - sceneWidth) * 0.5f;
        float y = (OreGuiScale.height() - sceneHeight) * 0.5f;
        viewport.set(x, y, sceneWidth, sceneHeight);
        scene.layout(viewport);
        scene.update(FRAME_SECONDS);
    }
}