package dev.hiore.components.platform;

import dev.hiore.theme.SoundRole;

public interface ISoundPlayer {
    void play(SoundRole role, float volume, float pitch);
}