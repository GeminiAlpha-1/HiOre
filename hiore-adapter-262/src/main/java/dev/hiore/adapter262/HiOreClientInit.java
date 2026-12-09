package dev.hiore.adapter262;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * Client initialisation for HiOre (E6). Registers a single global, unbound-by-default key mapping
 * that opens the mod switcher. 26.2 identifies key categories by {@link Identifier}; the display
 * name resolves from {@code key.category.hiore.hiore}.
 */
public final class HiOreClientInit implements ClientModInitializer {
    private static final String OPEN_MENU_KEY = "key.hiore.open_menu";

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = new KeyMapping.Category(Identifier.tryParse("hiore:hiore"));
        KeyMapping openMenu = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                OPEN_MENU_KEY, InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), category));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (openMenu.consumeClick() && Minecraft.getInstance().gui.screen() == null) {
                HiOreScreenRegistry.openLastOrDefault();
            }
        });
    }
}