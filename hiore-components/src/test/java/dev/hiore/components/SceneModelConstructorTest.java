package dev.hiore.components;

import dev.hiore.components.scene.SceneInstance;
import dev.hiore.components.scene.SceneModel;
import dev.hiore.core.geom.Rect2f;
import dev.hiore.theme.OreTokens;
import dev.hiore.theme.SizeToken;
import dev.hiore.theme.Space;
import dev.hiore.theme.TypeRole;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * P49: {@code SceneModel}'s public constructor must be reachable from another package (this test is
 * in {@code dev.hiore.components}, the model in {@code dev.hiore.components.scene}), so third-party
 * code can build a scene without {@code SceneBuilder}.
 */
class SceneModelConstructorTest {

    @Test
    void publicConstructorBuildsAndInstantiates() {
        IWidgetFactory<OreLabel> labelFactory = context ->
                new OreLabel(context, new LiteralText("Direct"), TypeRole.BODY,
                        LabelOverflow.CLIP, 200);
        SceneModel model = new SceneModel(SizeToken.MODAL_W_MD, SizeToken.MODAL_W_SM,
                OreTokens.DARK, Space.XS, Space.XXS, List.of(labelFactory));

        assertEquals(2, model.widgetCount(), "root + one entry");
        assertEquals(SizeToken.MODAL_W_MD.value(), model.width(), 0.01f);
        assertEquals(SizeToken.MODAL_W_SM.value(), model.height(), 0.01f);

        SceneInstance instance = model.instantiate(TestFixtures.context());
        instance.layout(new Rect2f(0f, 0f, 320f, 220f));
        assertNotNull(find(instance.root(), OreLabel.class));
    }

    @Test
    void wideSceneTokensSupport448And480() {
        IWidgetFactory<OreLabel> factory = context ->
                new OreLabel(context, new LiteralText("wide"), TypeRole.BODY,
                        LabelOverflow.CLIP, 200);
        SceneModel wide = new SceneModel(SizeToken.SCENE_WIDE, SizeToken.MODAL_W_MD,
                OreTokens.DARK, Space.XS, Space.XXS, List.of(factory));
        assertEquals(448f, wide.width(), 0.001f);

        SceneModel extraWide = new SceneModel(SizeToken.SCENE_EXTRA_WIDE, SizeToken.MODAL_W_MD,
                OreTokens.DARK, Space.XS, Space.XXS, List.of(factory));
        assertEquals(480f, extraWide.width(), 0.001f);
    }

    private static <T extends OreWidget> T find(OreWidget root, Class<T> type) {
        if (type.isInstance(root)) {
            return type.cast(root);
        }
        for (OreWidget child : root.children()) {
            T match = find(child, type);
            if (match != null) {
                return match;
            }
        }
        return null;
    }
}