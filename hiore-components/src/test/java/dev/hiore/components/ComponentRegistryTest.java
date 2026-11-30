package dev.hiore.components;

import dev.hiore.theme.TypeRole;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ComponentRegistryTest {
    private static final WidgetKey<OreLabel> LABEL = WidgetKey.of("label");
    private static final WidgetKey<OreLabel> EXPERIMENTAL = WidgetKey.of("exp");

    @Test
    void createsRegisteredWidget() {
        ComponentContext context = TestFixtures.context();
        ComponentRegistry registry = new ComponentRegistry()
                .register(LABEL, ctx -> new OreLabel(ctx, TestFixtures.text("demo"),
                        TypeRole.CAPTION, LabelOverflow.CLIP, 100));

        OreLabel widget = registry.create(LABEL, context);

        assertNotNull(widget);
        assertTrue(registry.contains(LABEL));
        assertTrue(registry.keys().contains(WidgetKey.<OreLabel>of("label")));
    }

    @Test
    void featureFlagCanDisableExperimentalWidget() {
        ComponentContext context = TestFixtures.context();
        ComponentRegistry registry = new ComponentRegistry()
                .setFeatureFlags(feature -> !feature.equals("experimental"))
                .register(EXPERIMENTAL, "experimental", ctx -> new OreLabel(ctx, TestFixtures.text("exp"),
                        TypeRole.CAPTION, LabelOverflow.CLIP, 100));

        assertNull(registry.create(EXPERIMENTAL, context));
        assertTrue(registry.contains(EXPERIMENTAL));
    }

    @Test
    void unknownWidgetFailsFast() {
        ComponentRegistry registry = new ComponentRegistry();
        assertThrows(IllegalArgumentException.class,
                () -> registry.create(WidgetKey.<OreLabel>of("missing"), TestFixtures.context()));
    }
}