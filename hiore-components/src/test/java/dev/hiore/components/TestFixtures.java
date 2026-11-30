package dev.hiore.components;

import dev.hiore.components.platform.IClipboard;
import dev.hiore.components.platform.IGameObjectRenderer;
import dev.hiore.components.platform.IKeybindBridge;
import dev.hiore.components.platform.ISoundPlayer;
import dev.hiore.components.platform.ITextMeasurer;
import dev.hiore.components.platform.ITextSource;
import dev.hiore.components.platform.ITimeSource;

import dev.hiore.components.platform.TextMetrics;
import dev.hiore.theme.OreTokens;

import java.util.ArrayList;
import java.util.List;

final class TestFixtures {
    private TestFixtures() {
    }

    static ComponentContext context() {
        return context(null, text -> text.key());
    }

    static ComponentContext context(IGameObjectRenderer gameObjectRenderer) {
        return context(gameObjectRenderer, text -> text.key());
    }

    static ComponentContext context(ITextSource textSource) {
        return context(null, textSource);
    }

    static ComponentContext context(IGameObjectRenderer gameObjectRenderer, ITextSource textSource) {
        ITextMeasurer measurer = (text, role, maxWidth) -> {
            String value = text.key();
            int width = value.length() * 6;
            int lineHeight = OreTokens.DARK.type(role).lineHeight();
            if (maxWidth > 0f && width > maxWidth) {
                int chars = Math.max(1, (int) (maxWidth / 6f));
                List<String> lines = new ArrayList<>();
                for (int i = 0; i < value.length(); i += chars) {
                    lines.add(value.substring(i, Math.min(value.length(), i + chars)));
                }
                return new TextMetrics(chars * 6, lineHeight * lines.size(), lineHeight,
                        1, Math.max(1, lineHeight - 2), lines);
            }
            return new TextMetrics(width, lineHeight, lineHeight, 1,
                    Math.max(1, lineHeight - 2), List.of(value));
        };
        IClipboard clipboard = new IClipboard() {
            private String value = "";

            @Override
            public String get() {
                return value;
            }

            @Override
            public void set(String text) {
                value = text;
            }
        };
        ISoundPlayer sound = (role, volume, pitch) -> {
        };
        IKeybindBridge keybind = new IKeybindBridge() {
            @Override
            public String displayName(int keyCode) {
                return Integer.toString(keyCode);
            }

            @Override
            public boolean conflicts(int firstKeyCode, int secondKeyCode) {
                return firstKeyCode == secondKeyCode;
            }
        };
        ITimeSource time = () -> 0.016f;
        return new ComponentContext(OreTokens.DARK, textSource, measurer,
                clipboard, sound, keybind, time, gameObjectRenderer);
    }

    static void fillSurface(ComponentContext context, OreSurface surface, int width, int height) {
        surface.style().width(width).height(height).padding(new dev.hiore.core.geom.Insets(0f, 0f, 0f, 0f)).gap(0f);
    }

    static LiteralText text(String value) {
        return new LiteralText(value);
    }
}