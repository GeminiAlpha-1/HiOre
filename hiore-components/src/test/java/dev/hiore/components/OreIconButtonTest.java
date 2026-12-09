package dev.hiore.components;

import dev.hiore.components.platform.IRenderContext;
import dev.hiore.components.platform.IText;
import dev.hiore.core.geom.Rect2f;
import dev.hiore.theme.ColorRole;
import dev.hiore.theme.OreTokens;
import dev.hiore.theme.TypeRole;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** E5: MENU icon, OreIconButton dual modes, hit padding and active render state. */
class OreIconButtonTest {
    private static OreIconButton laidOut(OreIconButton button, int size) {
        ComponentTree tree = new ComponentTree(button);
        tree.layout(new Rect2f(0f, 0f, size, size));
        tree.layout(new Rect2f(0f, 0f, size, size));
        return button;
    }

    @Test
    void menuIconRegisteredAndDrawable() {
        assertTrue(IconRegistry.isRegistered(OreIcons.MENU));
        assertNotNull(IconRegistry.get(OreIcons.MENU));
        assertTrue(IconRegistry.get(OreIcons.MENU).grid() == 16);
        assertTrue(IconRegistry.get(OreIcons.MENU).runCount() > 0);
        assertTrue(OreIcons.all().contains(OreIcons.MENU));

        OreIconButton button = laidOut(new OreIconButton(TestFixtures.context(), OreIcons.MENU, 16,
                () -> {
                }), 16);
        RecordingContext ctx = new RecordingContext();
        button.renderBackground(ctx);
        assertTrue(ctx.pixelCount > 0, "MENU icon must submit pixels");
    }

    @Test
    void iconKeyModeDrawsPixels() {
        OreIconButton button = laidOut(new OreIconButton(TestFixtures.context(), OreIcons.CLOSE, 12,
                () -> {
                }), 12);
        RecordingContext ctx = new RecordingContext();
        button.renderBackground(ctx);
        assertTrue(ctx.pixelCount > 0);
    }

    @Test
    void textureModeSubmitsTexture() {
        OreIconButton button = laidOut(new OreIconButton(TestFixtures.context(),
                "flymetothemcoo:textures/gui/icons/action_maintenance.png", 12, () -> {
                }), 12);
        RecordingContext ctx = new RecordingContext();
        button.renderBackground(ctx);
        assertTrue(ctx.textureCount == 1, "texture mode must submit one texture");
        assertTrue(ctx.lastTextureId.contains("action_maintenance.png"));
    }

    @Test
    void hitPaddingExpandsPointerArea() {
        OreIconButton button = laidOut(new OreIconButton(TestFixtures.context(), OreIcons.CLOSE, 12,
                () -> {
                }), 12);
        // bounds are (0,0,12,12); default hitPadding 2f.
        assertSame(button, button.hitTest(13f, 6f), "just outside bounds but inside padding");
        assertNull(button.hitTest(20f, 6f), "beyond the padding must miss");
        button.setHitPadding(0f);
        assertNull(button.hitTest(13f, 6f), "padding 0 uses the strict bounds");
    }

    @Test
    void activeStateUsesAccent() {
        OreIconButton button = laidOut(new OreIconButton(TestFixtures.context(), OreIcons.CLOSE, 12,
                () -> {
                }), 12);
        button.setActive(true);
        assertTrue(button.isActive());
        RecordingContext ctx = new RecordingContext();
        button.renderBackground(ctx);
        int accent = OreTokens.DARK.color(ColorRole.ACCENT_DEFAULT);
        assertTrue(ctx.argbs.contains(accent), "active state must render ACCENT_DEFAULT");
    }

    private static final class RecordingContext implements IRenderContext {
        private int pixelCount;
        private int textureCount;
        private String lastTextureId;
        private final List<Integer> argbs = new ArrayList<>();

        @Override
        public void begin() {
        }

        @Override
        public void end() {
        }

        @Override
        public void submitPixelRect(Rect2f rect, int argb) {
            pixelCount++;
            argbs.add(argb);
        }

        @Override
        public void submitSdfRect(Rect2f rect, int argb, float radius, float border) {
            argbs.add(argb);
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

        @Override
        public void submitTexture(String textureId, Rect2f rect, int tintArgb) {
            textureCount++;
            lastTextureId = textureId;
        }
    }
}