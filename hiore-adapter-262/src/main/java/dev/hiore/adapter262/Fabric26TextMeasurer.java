package dev.hiore.adapter262;

import dev.hiore.components.platform.IText;
import dev.hiore.components.platform.ITextMeasurer;
import dev.hiore.components.platform.ITextSource;
import dev.hiore.components.platform.TextMetrics;
import dev.hiore.core.text.TextGeometry;
import dev.hiore.core.text.TextLayout;
import dev.hiore.theme.OreTheme;
import dev.hiore.theme.TypeRole;
import dev.hiore.theme.TypeStyle;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.navigation.ScreenRectangle;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Fabric26TextMeasurer implements ITextMeasurer {
    private static final int INK_CACHE_LIMIT = 256;

    private final ITextSource textSource;
    private final OreTheme theme;
    private final Map<String, Ink> bodyInk = new HashMap<>();
    private final Map<String, Ink> displayInk = new HashMap<>();
    private int fontGeneration = OreFonts.generation();
    private int textGeneration;

    public Fabric26TextMeasurer(ITextSource textSource, OreTheme theme) {
        this.textSource = textSource;
        this.theme = theme;
    }

    /**
     * Drops glyph ink caches after a language/resource reload or font switch (P30-12).
     */
    public void invalidate() {
        bodyInk.clear();
        displayInk.clear();
        fontGeneration = OreFonts.generation();
        textGeneration = textSource.generation();
    }

    @Override
    public TextMetrics measure(IText text, TypeRole role, float maxWidth) {
        int font = OreFonts.generation();
        if (font != fontGeneration || textSource.generation() != textGeneration) {
            fontGeneration = font;
            textGeneration = textSource.generation();
            bodyInk.clear();
            displayInk.clear();
        }
        String resolved = textSource.resolve(text);
        TypeStyle style = theme.type(role);
        try {
            boolean display = FontRole.useDisplay(role, resolved);
            Font roleFont = display ? MinecraftFonts.display() : MinecraftFonts.body();
            Ink ink = ink(roleFont, display ? displayInk : bodyInk, resolved);
            int fullWidth = roleFont.width(resolved);
            if (!(maxWidth > 0f) || fullWidth <= maxWidth) {
                return new TextMetrics(fullWidth, style.lineHeight(), roleFont.lineHeight,
                        ink.top(), ink.height(), List.of(resolved));
            }
            TextLayout layout = new TextLayout();
            TextGeometry.wrap(resolved, maxWidth, value -> roleFont.width(value.toString()), 64, layout);
            int widest = 0;
            for (String line : layout.lines()) {
                widest = Math.max(widest, roleFont.width(line));
            }
            Ink firstLine = layout.lines().isEmpty()
                    ? ink
                    : ink(roleFont, display ? displayInk : bodyInk, layout.lines().get(0));
            return new TextMetrics(widest, layout.size() * style.lineHeight(), roleFont.lineHeight,
                    firstLine.top(), firstLine.height(), layout.lines());
        } catch (IllegalStateException exception) {
            return new TextMetrics(0, style.lineHeight(), style.lineHeight(), 0, 0,
                    List.of(resolved));
        }
    }

    private static Ink ink(Font roleFont, Map<String, Ink> cache, String value) {
        Ink cached = cache.get(value);
        if (cached != null) {
            return cached;
        }
        Ink measured = measureInk(roleFont, value);
        if (cache.size() >= INK_CACHE_LIMIT) {
            cache.clear();
        }
        cache.put(value, measured);
        return measured;
    }

    private static Ink measureInk(Font roleFont, String value) {
        if (value.isEmpty()) {
            return new Ink(0, 0);
        }
        Font.PreparedText prepared = roleFont.prepareText(value, 0f, 0f, 0, false, 0);
        ScreenRectangle bounds = prepared.bounds();
        if (bounds == null || bounds.height() <= 0) {
            return new Ink(0, 0);
        }
        return new Ink(bounds.top(), bounds.height());
    }

    private record Ink(int top, int height) {
    }
}