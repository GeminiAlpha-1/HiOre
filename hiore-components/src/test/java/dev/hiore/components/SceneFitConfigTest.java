package dev.hiore.components;

import dev.hiore.api.FitPolicy;
import dev.hiore.api.SceneSize;
import dev.hiore.components.scene.SceneBuilder;
import dev.hiore.components.scene.SceneModel;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** E2: fit configuration flows from SceneBuilder into the immutable SceneModel. */
class SceneFitConfigTest {
    @Test
    void defaultsMatchSpec() {
        SceneModel model = SceneBuilder.create(SceneSize.MEDIUM).build();
        assertEquals(FitPolicy.NONE, model.fitPolicy());
        assertEquals(0.25f, model.minFitScale(), 0.0001f);
        assertEquals(1.0f, model.maxFitScale(), 0.0001f);
        assertEquals(8f, model.fitMargin(), 0.0001f);
    }

    @Test
    void builderSettersPropagateToModel() {
        SceneModel model = SceneBuilder.create(SceneSize.MEDIUM)
                .fitPolicy(FitPolicy.CONTAIN)
                .minFitScale(0.5f)
                .maxFitScale(2f)
                .fitMargin(16f)
                .build();
        assertEquals(FitPolicy.CONTAIN, model.fitPolicy());
        assertEquals(0.5f, model.minFitScale(), 0.0001f);
        assertEquals(2f, model.maxFitScale(), 0.0001f);
        assertEquals(16f, model.fitMargin(), 0.0001f);
    }

    @Test
    void validationRejectsInvalidScalesAndClampsMargin() {
        SceneBuilder builder = SceneBuilder.create(SceneSize.MEDIUM);
        assertThrows(IllegalArgumentException.class, () -> builder.minFitScale(0f));
        SceneBuilder withMin = SceneBuilder.create(SceneSize.MEDIUM).minFitScale(0.6f);
        assertThrows(IllegalArgumentException.class, () -> withMin.maxFitScale(0.4f));
        assertEquals(0f, SceneBuilder.create(SceneSize.MEDIUM).fitMargin(-5f).build().fitMargin(),
                0.0001f);
    }
}