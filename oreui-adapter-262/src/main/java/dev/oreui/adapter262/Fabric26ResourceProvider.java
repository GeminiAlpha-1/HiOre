package dev.oreui.adapter262;

import dev.oreui.components.platform.IResourceProvider;
import dev.oreui.core.geom.Insets;
import dev.oreui.theme.AssetKey;
import dev.oreui.theme.OreTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.EnumSet;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Maps {@link AssetKey}s through the theme and degrades missing assets to a placeholder id, warning
 * once per key instead of throwing (P26-7B).
 */
public final class Fabric26ResourceProvider implements IResourceProvider {
    private static final Logger LOG = LoggerFactory.getLogger("oreui-adapter");
    private static final String PLACEHOLDER = "oreui:missing";

    private final OreTheme theme;
    private final Predicate<String> exists;
    private final Set<AssetKey> warned = EnumSet.noneOf(AssetKey.class);

    public Fabric26ResourceProvider(OreTheme theme) {
        this(theme, Fabric26ResourceProvider::resourceExists);
    }

    Fabric26ResourceProvider(OreTheme theme, Predicate<String> exists) {
        this.theme = theme;
        this.exists = exists;
    }

    @Override
    public SpriteInfo sprite(AssetKey key, int width, int height) {
        return new SpriteInfo(resolve(key), width, height);
    }

    @Override
    public NineSliceInfo nineSlice(AssetKey key, Insets insets) {
        return new NineSliceInfo(resolve(key), insets);
    }

    private String resolve(AssetKey key) {
        String asset = theme.asset(key);
        if (exists.test(asset)) {
            return asset;
        }
        if (warned.add(key)) {
            LOG.warn("[oreui] missing asset {} for {} — using placeholder", asset, key);
        }
        return PLACEHOLDER;
    }

    private static boolean resourceExists(String id) {
        Minecraft client;
        try {
            client = Minecraft.getInstance();
        } catch (RuntimeException exception) {
            return true;
        }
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