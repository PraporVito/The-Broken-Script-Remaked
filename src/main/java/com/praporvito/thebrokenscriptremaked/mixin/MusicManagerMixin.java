package com.praporvito.thebrokenscriptremaked.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.MusicManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MusicManager.class)
public class MusicManagerMixin {

    @Shadow private int nextSongDelay;
    @Shadow private SoundInstance currentMusic;

    @Inject(method = "tick", at = @At("HEAD"))
    private void onTick(CallbackInfo ci) {
        // 1. Если ванильный менеджер запустил какой-то трек, принудительно тушим его через SoundManager
        if (this.currentMusic != null) {
            Minecraft.getInstance().getSoundManager().stop(this.currentMusic);
            this.currentMusic = null;
        }

        // 2. Замораживаем таймер ожидания следующего трека, чтобы игра даже не пыталась ничего подбирать
        this.nextSongDelay = 10000;
    }
}
