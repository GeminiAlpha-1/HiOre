package dev.oreui.adapter262;

import dev.oreui.components.platform.IResourceProvider;
import dev.oreui.core.geom.Insets;
import dev.oreui.theme.AssetKey;
import dev.oreui.theme.OreTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Maps {@link AssetKey}s through the theme and degrades missing assets to a placeholder id, warning
 * once per key instead of throwing (P26-7B). Resolved ids are cached and dropped when the resource
 * manager instance changes or {@link #invalidate()} is called (P30-13).
 */
public final class Fabric26ResourceProvider implements IResourceProvider {
    private static final Logger LOG = LoggerFactory.getLogger("oreui-adapter");
    private static final String PLACEHOLDER = "oreui:missing";

    private final OreTheme theme;
    private final Predicate<String> exists;
    private final Set<AssetKey> warned = EnumSet.noneOf(AssetKey.class);
    private final Map<AssetKey, String> cache = new EnumMap<>(AssetKey.class);
    private Object lastManager;

    public Fabric26ResourceProvider(OreTheme theme) {
        this(theme, Fabric26ResourceProvider::resourceExists);
    }

    Fabric26ResourceProvider(OreTheme theme, Predicate<String> exists) {
        this.theme = theme;
        this.exists = exists;
    }

    /**
     * Drops cached ids after a language/resource reload. Missing-asset warnings stay deduplicated.
     */
    public void invalidate() {
        cache.clear();
    }

    @Override
    public SpriteInfo sprite(AssetKey key, int width, int height) {
        return new SpriteInfo(resolve(key), width, height);
    }

    @Override
    public NineSliceInfo nineSlice(AssetKey key, Insets insets) {
        return new NineSliceInfo(resolve(key), insets);
    }

    @Override
    public boolean isMissing(AssetKey key) {
        return PLACEHOLDER.equals(resolve(key));
    }

    private String resolve(AssetKey key) {
        if (reloaded()) {
            cache.clear();
        }
        String cached = cache.get(key);
        if (cached != null) {
            return cached;
        }
        String asset = theme.asset(key);
        String resolved;
        if (exists.test(asset)) {
            resolved = asset;
        } else {
            if (warned.add(key)) {
                LOG.warn("[oreui] missing asset {} for {} — using placeholder", asset, key);
            }
            resolved = PLACEHOLDER;
        }
        cache.put(key, resolved);
        return resolved;
    }

    private boolean reloaded() {
        var client = client();
        if (client == null) {
            return false;
        }
        var manager = client.getResourceManager();
        if (manager == lastManager) {
            return false;
        }
        lastManager = manager;
        return true;
    }

    private static Minecraft client() {
        try {
            return Minecraft.getInstance();
        } catch (Throwable throwable) {
            return null;
        }
    }

    private static boolean resourceExists(String id) {
        Minecraft client = client();
        if (client == null || client.getResourceManager() == null) {
            return true;
        }
        try {
            return client.getResourceManager().getResource(Identifier.parse(id)).isPresent();
        } catch (RuntimeException exception) {
            return false;
        }
    }
}