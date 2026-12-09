package dev.hiore.testmod;

import dev.hiore.adapter262.HiOreHost;
import dev.hiore.api.FitPolicy;
import dev.hiore.components.ControlSize;
import dev.hiore.components.ProgressStyle;
import dev.hiore.components.ScrollBarPolicy;
import dev.hiore.components.scene.SceneBuilder;
import dev.hiore.components.scene.SceneModel;
import dev.hiore.theme.ButtonVariant;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * E2 demo: a base canvas of 448×480 mounted with {@link FitPolicy#CONTAIN}. Resize the window or
 * change the GUI scale to observe uniform scaling, centring and correct pointer hit-testing.
 */
public final class HiOreFitDemoScreen extends Screen {
    private HiOreHost host;

    public HiOreFitDemoScreen() {
        super(Component.literal("HiOre FitPolicy.CONTAIN"));
    }

    @Override
    protected void init() {
        if (host != null) {
            return;
        }
        host = HiOreHost.mount(this, scene());
    }

    private static SceneModel scene() {
        return SceneBuilder.create(448f, 480f)
                .fitPolicy(FitPolicy.CONTAIN)
                .fitMargin(12f)
                .label("E2 FitPolicy.CONTAIN 等比适配")
                .label("调整窗口大小或切换 GUI scale：整页均匀缩放、居中留边、指针命中正确")
                .button("主按钮 (PRIMARY)", ButtonVariant.PRIMARY, ControlSize.MD, () -> {
                })
                .button("次按钮 (SECONDARY)", ButtonVariant.SECONDARY, ControlSize.SM, () -> {
                })
                .toggle(true)
                .slider(0.5f)
                .progressBar(ProgressStyle.CONTINUOUS, 0.4f)
                .itemGrid(9, 1, 2, 3, 4, 5, 6, 7, 8, 9)
                .scrollPane(ScrollBarPolicy.AUTO,
                        SceneBuilder.column().label("row 1").label("row 2").label("row 3"))
                .build();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}