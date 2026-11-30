package dev.hiore.adapter262;

import dev.hiore.components.platform.ITimeSource;
import net.minecraft.client.Minecraft;

public final class Fabric26TimeSource implements ITimeSource {
    @Override
    public float deltaSeconds() {
        return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaTicks() / 20f;
    }
}