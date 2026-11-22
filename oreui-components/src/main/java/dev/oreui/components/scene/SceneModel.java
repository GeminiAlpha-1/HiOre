package dev.oreui.components.scene;

import dev.oreui.components.ComponentContext;
import dev.oreui.components.ComponentTree;
import dev.oreui.components.OreSurface;
import dev.oreui.components.OreWidget;
import dev.oreui.components.SurfaceVariant;
import dev.oreui.components.IWidgetFactory;
import dev.oreui.core.geom.Insets;
import dev.oreui.layout.LayoutStyle;
import dev.oreui.theme.OreTheme;
import dev.oreui.theme.Space;


import java.util.List;

/**
 * Declarative scene description: widgets are declared with tokens and instantiated against a
 * platform {@link ComponentContext} at mount time. The model itself is pure Java and never touches
 * Minecraft types or the render context (P26-2).
 */
public final class SceneModel {
    private final float width;
    private final float height;
    private final OreTheme theme;
    private final Space padding;
    private final Space gap;
    private final List<IWidgetFactory<? extends OreWidget>> entries;

    SceneModel(float width, float height, OreTheme theme, Space padding, Space gap,
               List<IWidgetFactory<? extends OreWidget>> entries) {
        this.width = width;
        this.height = height;
        this.theme = theme;
        this.padding = padding;
        this.gap = gap;
        this.entries = List.copyOf(entries);
    }

    public float width() {
        return width;
    }

    public float height() {
        return height;
    }

    public OreTheme theme() {
        return theme;
    }

    public Space padding() {
        return padding;
    }

    public Space gap() {
        return gap;
    }

    public int widgetCount() {
        return 1 + entries.size();
    }

    public SceneInstance instantiate(ComponentContext context) {
        OreSurface root = new OreSurface(context, SurfaceVariant.PANEL);
        int p = padding.value();
        root.style().direction(LayoutStyle.Direction.COLUMN)
                .width(width).height(height)
                .padding(new Insets(p, p, p, p)).gap(gap.value());
        buildChildren(root, context);
        ComponentTree tree = new ComponentTree(root);
        return new SceneInstance(root, tree);
    }

    void addTo(OreWidget parent, ComponentContext context) {
        buildChildren(parent, context);
    }

    private void buildChildren(OreWidget parent, ComponentContext context) {
        for (IWidgetFactory<? extends OreWidget> entry : entries) {
            parent.addChild(entry.create(context));
        }
    }

}