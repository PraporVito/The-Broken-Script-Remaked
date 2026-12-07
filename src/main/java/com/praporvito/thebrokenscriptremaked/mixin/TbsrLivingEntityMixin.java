package com.praporvito.thebrokenscriptremaked.mixin;

import com.praporvito.thebrokenscriptremaked.util.ILivingEntityMixin;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class TbsrLivingEntityMixin implements ILivingEntityMixin {

    @Shadow protected int attackStrengthTicker;

    @Override
    public void tbsr$setAttackStrengthTicker(int ticker) {
        this.attackStrengthTicker = ticker;
    }

    @Inject(method = "setSprinting", at = @At("HEAD"), cancellable = true)
    private void tbsr$disableSprinting(boolean sprinting, CallbackInfo ci) {
        if (sprinting) {
            ci.cancel();
        }
    }
}
