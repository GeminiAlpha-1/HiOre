package dev.oreui.testmod;

import dev.oreui.adapter262.OreUiHost;
import dev.oreui.api.SceneSize;
import dev.oreui.components.AccordionMode;
import dev.oreui.components.BadgeSeverity;
import dev.oreui.components.ControlSize;
import dev.oreui.components.InputValidation;
import dev.oreui.components.ProgressStyle;
import dev.oreui.components.ScrollBarPolicy;
import dev.oreui.components.scene.SceneBuilder;
import dev.oreui.components.scene.SceneModel;
import dev.oreui.theme.ButtonVariant;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Live proof of the one-call declarative mount: the whole screen is a single {@link SceneBuilder}
 * chain handed to {@link OreUiHost#mount} (P26-2 / P26-8).
 */
public final class OreSceneDemoScreen extends Screen {
    private OreUiHost host;

    public OreSceneDemoScreen() {
        super(Component.literal("OreUI Scene DSL"));
    }

    @Override
    protected void init() {
        if (host != null) {
            return;
        }
        host = OreUiHost.mount(this, scene());
    }

    private static SceneModel scene() {
        return SceneBuilder.create(SceneSize.LARGE)
                .label("OreUI Scene DSL")
                .button("Primary", ButtonVariant.PRIMARY, ControlSize.MD, () -> {
                })
                .button("Secondary", ButtonVariant.SECONDARY, ControlSize.SM, () -> {
                })
                .toggle(true)
                .slider(0.4f)
                .progressBar(ProgressStyle.CONTINUOUS, 0.6f)
                .textField(InputValidation.TEXT, 64, "hello")
                .badge("29 widgets", BadgeSeverity.INFO)
                .accordion(AccordionMode.SINGLE, "Details",
                        SceneBuilder.column().label("Scene content"))
                .scrollPane(ScrollBarPolicy.AUTO,
                        SceneBuilder.column().label("row 1").label("row 2").label("row 3"))
                .itemGrid(9, 1, 2, 3, 4, 5, 6, 7, 8, 9)
                .build();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}