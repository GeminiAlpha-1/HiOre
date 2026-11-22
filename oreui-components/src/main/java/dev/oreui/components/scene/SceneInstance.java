package dev.oreui.components.scene;

import dev.oreui.components.ComponentTree;
import dev.oreui.components.OreWidget;
import dev.oreui.core.geom.Rect2f;

/**
 * Live widget tree produced by {@link SceneModel#instantiate(dev.oreui.components.ComponentContext)}.
 * Hosts drive layout/update here; rendering stays in the adapter because the scene package must not
 * touch {@code IRenderContext}.
 */
public final class SceneInstance {
    private final OreWidget root;
    private final ComponentTree tree;

    SceneInstance(OreWidget root, ComponentTree tree) {
        this.root = root;
        this.tree = tree;
    }

    public OreWidget root() {
        return root;
    }

    public ComponentTree tree() {
        return tree;
    }

    public void layout(Rect2f viewport) {
        tree.layout(viewport);
    }

    public void update(float deltaSeconds) {
        tree.update(deltaSeconds);
    }
}