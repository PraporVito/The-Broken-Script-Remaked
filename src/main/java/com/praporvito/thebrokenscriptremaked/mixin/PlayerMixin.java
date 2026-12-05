package com.praporvito.thebrokenscriptremaked.mixin;

import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public class PlayerMixin {

    // 1. Всегда разрешаем есть (для механики еды как в Alpha)
    @Inject(method = "canEat", at = @At("HEAD"), cancellable = true)
    private void forceCanEat(boolean canAlwaysEat, CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(true);
    }

    // 2. Всегда отдаём 100% силы удара (убирает штраф за клики без ожидания)
    @Inject(method = "getAttackStrengthScale", at = @At("HEAD"), cancellable = true)
    private void alwaysFullAttackStrength(float adjustTicks, CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(1.0F);
    }

    // 3. Отменяем сброс таймера атаки (оружие не опускается вниз после удара и смены слота)
    @Inject(method = "resetAttackStrengthTicker", at = @At("HEAD"), cancellable = true)
    private void preventCooldownReset(CallbackInfo ci) {
        ci.cancel();
    }
}
