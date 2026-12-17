package dev.hiore.testmod;

import dev.hiore.adapter262.HiOreHost;
import dev.hiore.api.FitPolicy;
import dev.hiore.components.AccordionMode;
import dev.hiore.components.DropdownSize;
import dev.hiore.components.InputValidation;
import dev.hiore.components.ModalSize;
import dev.hiore.components.ScrollBarPolicy;
import dev.hiore.components.scene.SceneBuilder;
import dev.hiore.components.scene.SceneModel;
import dev.hiore.theme.SizeToken;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class HiOreAcceptanceScreen extends Screen {
    private HiOreHost host;
    private int ticks;

    public HiOreAcceptanceScreen() {
        super(Component.literal("HiOre Acceptance"));
    }

    @Override
    protected void init() {
        if (host == null) {
            host = HiOreHost.mount(this, scene());
        }
    }

    public void tickAcceptance(Minecraft client) {
        ticks++;
        if (ticks == 20) {
            System.out.println("[hiore-acceptance] ready screen=" + width + "x" + height
                    + " focus=" + (host.scene().tree().focused() == null ? "none" : "set"));
        }
    }

    private static SceneModel scene() {
        SceneBuilder rows = SceneBuilder.column()
                .label("HiOre 交互验收")
                .label("1. 输入中文和表情，按 Tab 切换焦点")
                .textField(InputValidation.TEXT, 64, "type here")
                .label("2. 展开下拉框，按 Esc 后重新打开并选择")
                .dropdown(DropdownSize.FULL_WIDTH, "Alpha", "Beta", "Gamma")
                .label("3. 收起再展开，检查上方文字与边框是否跳动")
                .accordion(AccordionMode.MULTI, "General", SceneBuilder.column().label("General content"))
                .accordion(AccordionMode.MULTI, "Advanced", SceneBuilder.column().label("Advanced content"))
                .label("4. 点击列表文字后按 PgDn / PgUp，或拖动右侧滑块")
                .scrollPane(ScrollBarPolicy.ALWAYS, SizeToken.SCROLL_HEIGHT,
                        SceneBuilder.column().label("row 01").label("row 02").label("row 03")
                                .label("row 04").label("row 05").label("row 06").label("row 07")
                                .label("row 08").label("row 09").label("row 10").label("row 11")
                                .label("row 12"))
                .modal(ModalSize.DIALOG_MD, "Modal test", "Press Escape or click the backdrop to close.");
        return SceneBuilder.create(SizeToken.SCENE_WIDE, SizeToken.MODAL_W_MD)
                .fitPolicy(FitPolicy.CONTAIN)
                .scrollPane(ScrollBarPolicy.ALWAYS, rows).build();
    }
}
