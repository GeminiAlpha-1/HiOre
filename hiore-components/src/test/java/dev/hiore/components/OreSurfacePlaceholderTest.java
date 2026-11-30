package dev.hiore.components;

import dev.hiore.components.platform.IResourceProvider;
import dev.hiore.components.platform.IRenderContext;
import dev.hiore.components.platform.IText;
import dev.hiore.core.geom.Insets;
import dev.hiore.core.geom.Rect2f;
import dev.hiore.theme.AssetKey;
import dev.hiore.theme.ColorRole;
import dev.hiore.theme.OreTokens;
import dev.hiore.theme.TypeRole;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OreSurfacePlaceholderTest {
    @Test
    void missingAssetDrawsVisiblePlaceholderBlock() {
        ComponentContext context = TestFixtures.context().setResourceProvider(new MissingProvider());
        OreSurface surface = surface(context);
        surface.setBackgroundAsset(AssetKey.PANEL_NINE_SLICE);

        RecordingContext ctx = render(surface);

        int danger = OreTokens.DARK.color(ColorRole.DANGER_DEFAULT);
        assertTrue(ctx.draws.stream().anyMatch(draw -> draw.argb() == danger
                && draw.rect().width() == 80f && draw.rect().height() == 40f));
    }

    @Test
    void withoutProviderSurfaceKeepsStockFill() {
        ComponentContext context = TestFixtures.context();
        OreSurface surface = surface(context);
        surface.setBackgroundAsset(AssetKey.PANEL_NINE_SLICE);

        RecordingContext ctx = render(surface);

        int danger = OreTokens.DARK.color(ColorRole.DANGER_DEFAULT);
        assertFalse(ctx.draws.stream().anyMatch(draw -> draw.argb() == danger));
    }

    private static OreSurface surface(ComponentContext context) {
        OreSurface surface = new OreSurface(context, SurfaceVariant.PANEL);
        TestFixtures.fillSurface(context, surface, 80, 40);
        surface.layoutNode().frame().set(0f, 0f, 80f, 40f);
        surface.syncFrames();
        return surface;
    }

    private static RecordingContext render(OreSurface surface) {
        RecordingContext ctx = new RecordingContext();
        surface.renderBackground(ctx);
        return ctx;
    }

    private record Draw(Rect2f rect, int argb) {
    }

    private static final class MissingProvider implements IResourceProvider {
        @Override
        public SpriteInfo sprite(AssetKey key, int width, int height) {
            return new SpriteInfo("hiore:missing", width, height);
        }

        @Override
        public NineSliceInfo nineSlice(AssetKey key, Insets insets) {
            return new NineSliceInfo("hiore:missing", insets);
        }

        @Override
        public boolean isMissing(AssetKey key) {
            return true;
        }
    }

    private static final class RecordingContext implements IRenderContext {
        private final List<Draw> draws = new ArrayList<>();

        @Override
        public void begin() {
        }

        @Override
        public void end() {
        }

        @Override
        public void submitPixelRect(Rect2f rect, int argb) {
            draws.add(new Draw(new Rect2f(rect.x(), rect.y(), rect.width(), rect.height()), argb));
        }

        @Override
        public void submitSdfRect(Rect2f rect, int argb, float radius, float border) {
        }

        @Override
        public void submitText(IText text, float x, float y, TypeRole role, ColorRole color) {
        }

        @Override
        public void pushClip(Rect2f rect) {
        }

        @Override
        public void popClip() {
        }

        @Override
        public void pushTransform(float translateX, float translateY, float scale) {
        }

        @Override
        public void popTransform() {
        }

        @Override
        public void pushOpacity(float alpha) {
        }

        @Override
        public void popOpacity() {
        }
    }
}