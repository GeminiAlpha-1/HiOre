package dev.oreui.components.render;

import dev.oreui.components.IconKey;
import dev.oreui.components.platform.IText;
import dev.oreui.core.geom.Rect2f;
import dev.oreui.theme.Border;
import dev.oreui.theme.ColorRole;
import dev.oreui.theme.Radius;
import dev.oreui.theme.SizeToken;
import dev.oreui.theme.Space;
import dev.oreui.theme.TypeRole;

/**
 * Restricted primitive surface handed to {@link OreCustomRender}. It exposes submitted primitives
 * and token lookups only; it never exposes the raw {@code IRenderContext}.
 */
public interface CustomRenderContext {
    Rect2f bounds();

    int color(ColorRole role);

    float space(Space space);

    float size(SizeToken token);

    float radius(Radius radius);

    void rect(Rect2f rect, ColorRole role);

    void roundedRect(Rect2f rect, ColorRole role, Radius radius);

    void outline(Rect2f rect, ColorRole role, Border thickness);

    void text(Rect2f box, IText text, TypeRole role, ColorRole color);

    void icon(Rect2f box, IconKey key, ColorRole role);
}