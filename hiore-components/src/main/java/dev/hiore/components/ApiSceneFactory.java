package dev.hiore.components;

import dev.hiore.api.OreScene;
import dev.hiore.api.OreSceneFactory;
import dev.hiore.api.SceneSize;
import dev.hiore.components.scene.SceneBuilder;

public final class ApiSceneFactory implements OreSceneFactory {
    @Override
    public OreScene create(SceneSize size) {
        return SceneBuilder.create(size);
    }
}