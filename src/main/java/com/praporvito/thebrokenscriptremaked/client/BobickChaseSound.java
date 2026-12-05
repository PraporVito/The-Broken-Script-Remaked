package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.entity.BobickEntity;
import com.praporvito.thebrokenscriptremaked.sound.ModSounds;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

public class BobickChaseSound extends AbstractTickableSoundInstance {
    private final BobickEntity bobick;

    public BobickChaseSound(BobickEntity bobick) {
        super(ModSounds.BOBICK_CHASE_LOOP.get(), SoundSource.HOSTILE, SoundInstance.createUnseededRandom());
        this.bobick = bobick;
        this.looping = true; // Бесконечный цикл
        this.delay = 0;
        this.volume = 1.0F;
        this.pitch = 1.0F;
        this.attenuation = Attenuation.LINEAR;
        this.x = bobick.getX();
        this.y = bobick.getY();
        this.z = bobick.getZ();
    }

    @Override
    public void tick() {
        // Если Бобик умер, исчез или перестал преследовать — выключаем музыку
        if (this.bobick.isRemoved() || !this.bobick.isChasing()) {
            this.stop();
        } else {
            // Двигаем источник звука за Бобиком
            this.x = this.bobick.getX();
            this.y = this.bobick.getY();
            this.z = this.bobick.getZ();
        }
    }
}