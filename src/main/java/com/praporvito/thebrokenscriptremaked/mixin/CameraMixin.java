package com.praporvito.thebrokenscriptremaked.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow private Vec3 position;

    // В 1.21.1 этот метод возвращает org.joml.Vector3f
    @Shadow public abstract Vector3f getLookVector();

    @Inject(method = "setup", at = @At("RETURN"))
    private void onCameraSetup(BlockGetter level, Entity entity, boolean detached, boolean thirdPersonReverse, float partialTick, CallbackInfo ci) {
        if (Minecraft.getInstance().options.getCameraType() == CameraType.THIRD_PERSON_BACK) {
            float shiftRight = 0.5F; // Сдвиг на 0.5 блока вправо

            Vector3f look = this.getLookVector();
            // Вычисляем вектор "вправо" на основе вектора взгляда
            Vec3 right = new Vec3(-look.z, 0, look.x).normalize();

            // Смещаем позицию камеры
            this.position = this.position.add(right.scale(shiftRight));
        }
    }
}