package com.praporvito.thebrokenscriptremaked.mixin;

import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RangedAttribute.class)
public class MaxHealthUnlocker {
    @Inject(method = "sanitizeValue", at = @At("HEAD"), cancellable = true)
    private void bypassMaxHealthLimit(double value, CallbackInfoReturnable<Double> cir) {
        RangedAttribute attribute = (RangedAttribute)(Object)this;
        // Проверяем, что это именно атрибут здоровья, и снимаем лимит
        if (attribute.getDescriptionId().equals("attribute.name.generic.max_health")) {
            cir.setReturnValue(Math.max(0.0D, value));
        }
    }
}