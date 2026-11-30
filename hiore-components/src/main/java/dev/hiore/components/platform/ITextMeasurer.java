package dev.hiore.components.platform;

import dev.hiore.theme.TypeRole;

public interface ITextMeasurer {
    TextMetrics measure(IText text, TypeRole role, float maxWidth);
}