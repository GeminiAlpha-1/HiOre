package dev.hiore.adapter262;

import dev.hiore.components.platform.IResourceProvider;
import dev.hiore.core.geom.Insets;
import dev.hiore.theme.AssetKey;
import dev.hiore.theme.OreTokens;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

class Fabric26ResourceProviderTest {
    @Test
    void mapsAssetKeysThroughTheme() {
        Fabric26ResourceProvider provider = new Fabric26ResourceProvider(OreTokens.DARK, id -> true);
        IResourceProvider.SpriteInfo sprite = provider.sprite(AssetKey.SHADER_SDF_UI, 32, 16);
        assertEquals("hiore:sdf_ui", sprite.id());
        assertEquals(32, sprite.width());
        assertEquals(16, sprite.height());

        IResourceProvider.NineSliceInfo slice = provider.nineSlice(AssetKey.PANEL_NINE_SLICE,
                new Insets(1f, 2f, 3f, 4f));
        assertEquals("hiore:panel_nine_slice", slice.id());
        assertEquals(4f, slice.insets().left(), 0.0001f);
    }

    @Test
    void missingAssetFallsBackToPlaceholderWithoutThrowing() {
        Fabric26ResourceProvider provider = new Fabric26ResourceProvider(OreTokens.DARK, id -> false);

        assertEquals("hiore:missing", provider.sprite(AssetKey.PANEL_NINE_SLICE, 8, 8).id());
        assertEquals("hiore:missing", provider.nineSlice(AssetKey.SHADER_SDF_UI,
                new Insets(1f, 1f, 1f, 1f)).id());
    }

    @Test
    void cachesResolvedIdsUntilInvalidated() {
        AtomicInteger lookups = new AtomicInteger();
        Fabric26ResourceProvider provider = new Fabric26ResourceProvider(OreTokens.DARK, id -> {
            lookups.incrementAndGet();
            return true;
        });

        assertEquals("hiore:sdf_ui", provider.sprite(AssetKey.SHADER_SDF_UI, 8, 8).id());
        assertEquals("hiore:sdf_ui", provider.sprite(AssetKey.SHADER_SDF_UI, 8, 8).id());
        assertEquals(1, lookups.get());

        provider.invalidate();
        provider.sprite(AssetKey.SHADER_SDF_UI, 8, 8);
        assertEquals(2, lookups.get());
    }
}