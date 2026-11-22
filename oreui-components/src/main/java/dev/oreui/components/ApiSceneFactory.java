package dev.oreui.components;

import dev.oreui.api.OreScene;
import dev.oreui.api.OreSceneFactory;
import dev.oreui.api.SceneSize;
import dev.oreui.components.scene.SceneBuilder;

public final class ApiSceneFactory implements OreSceneFactory {
    @Override
    public OreScene create(SceneSize size) {
        return SceneBuilder.create(size);
    }
}