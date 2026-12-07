package com.praporvito.thebrokenscriptremaked.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class TbsrGuiMixin {

    @Shadow public int leftHeight;
    @Shadow public int rightHeight;

    @Redirect(method = "renderCrosshair", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getAttackStrengthScale(F)F"))
    private float tbsr$forceFullAttackStrengthForGui(LocalPlayer player, float adjustTicks) {
        return 1.0F;
    }

    @Inject(method = "renderFood", at = @At("HEAD"), cancellable = true)
    private void tbsr$removeHungerBar(GuiGraphics guiGraphics, Player player, int x, int y, CallbackInfo ci) {
        ci.cancel();
    }

    @Inject(method = "renderExperienceBar", at = @At("HEAD"), cancellable = true)
    private void tbsr$hideExperienceBar(GuiGraphics guiGraphics, int x, CallbackInfo ci) {
        ci.cancel();
    }

    @Inject(method = "renderExperienceLevel", at = @At("HEAD"), cancellable = true)
    private void tbsr$hideExperienceLevel(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        ci.cancel();
    }

    @Inject(method = "renderHealthLevel", at = @At("HEAD"))
    private void tbsr$moveHealthDown(GuiGraphics guiGraphics, CallbackInfo ci) {
        this.leftHeight -= 6;
        this.rightHeight -= 6;
    }
}
