package com.praporvito.thebrokenscriptremaked.mixin;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Gui.class)
public class GuiAttackIndicatorMixin {
    // Перехватываем вызов кулдауна для отрисовки прицела и всегда возвращаем 1.0 (полный)
    @Redirect(method = "renderCrosshair", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getAttackStrengthScale(F)F"))
    private float forceFullAttackStrengthForGui(LocalPlayer player, float adjustTicks) {
        return 1.0F;
    }
}