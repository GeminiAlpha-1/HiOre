package dev.hiore.components;

import dev.hiore.components.scene.SceneBuilder;
import dev.hiore.components.scene.SceneModel;
import dev.hiore.theme.SizeToken;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ScenePreferredGuiScaleTest {
    @Test
    void defaultsToFollowingTheGlobalScale() {
        SceneModel model = minimalScene().build();
        assertEquals(0, model.preferredGuiScale());
    }

    @Test
    void pinnedScaleIsCarriedIntoTheModel() {
        SceneModel model = minimalScene().preferredGuiScale(2).build();
        assertEquals(2, model.preferredGuiScale());
    }

    @Test
    void rejectsNegativeScale() {
        assertThrows(IllegalArgumentException.class, () -> minimalScene().preferredGuiScale(-1));
    }

    private static SceneBuilder minimalScene() {
        return SceneBuilder.create(SizeToken.MODAL_W_MD, SizeToken.MODAL_W_SM);
    }
}