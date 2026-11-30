package dev.hiore.testmod;

import dev.hiore.adapter262.HiOreHost;
import dev.hiore.api.SceneSize;
import dev.hiore.components.AccordionMode;
import dev.hiore.components.BadgeSeverity;
import dev.hiore.components.ControlSize;
import dev.hiore.components.InputValidation;
import dev.hiore.components.ProgressStyle;
import dev.hiore.components.ScrollBarPolicy;
import dev.hiore.components.scene.SceneBuilder;
import dev.hiore.components.scene.SceneModel;
import dev.hiore.theme.ButtonVariant;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Live proof of the one-call declarative mount: the whole screen is a single {@link SceneBuilder}
 * chain handed to {@link HiOreHost#mount} (P26-2 / P26-8).
 */
public final class HiOreSceneDemoScreen extends Screen {
    private HiOreHost host;

    public HiOreSceneDemoScreen() {
        super(Component.literal("HiOre Scene DSL"));
    }

    @Override
    protected void init() {
        if (host != null) {
            return;
        }
        host = HiOreHost.mount(this, scene());
    }

    private static SceneModel scene() {
        return SceneBuilder.create(SceneSize.LARGE)
                .label("HiOre Scene DSL")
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