package com.praporvito.thebrokenscriptremaked.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;

public class ErrParticle extends TextureSheetParticle {
    private final SpriteSet sprites;

    public ErrParticle(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, SpriteSet sprites) {
        super(level, x, y, z, xSpeed, ySpeed, zSpeed);
        this.sprites = sprites;

        // --- ДЛЯ СТАТИЧНОСТИ ---
        this.gravity = 0.0F; // Отключаем падение вниз
        this.xd = 0.0D;      // Обнуляем скорость по X
        this.yd = 0.0D;      // Обнуляем скорость по Y
        this.zd = 0.0D;      // Обнуляем скорость по Z
        // -----------------------

        this.scale(4.0F);
        this.lifetime = 20 + this.random.nextInt(20);
        this.hasPhysics = false;
        this.setSpriteFromAge(sprites);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    public void tick() {
        super.tick();
        this.setSpriteFromAge(this.sprites);
    }
}