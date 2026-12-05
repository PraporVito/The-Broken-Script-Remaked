package com.praporvito.thebrokenscriptremaked.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class GuiMixin {

    @Shadow
    public int leftHeight;

    @Shadow
    public int rightHeight;

    // 1. Убираем шкалу голода
    @Inject(method = "renderFood", at = @At("HEAD"), cancellable = true)
    private void removeHungerBar(GuiGraphics guiGraphics, Player player, int x, int y, CallbackInfo ci) {
        ci.cancel();
    }

    // 2. Убираем полоску опыта
    @Inject(method = "renderExperienceBar", at = @At("HEAD"), cancellable = true)
    private void hideExperienceBar(GuiGraphics guiGraphics, int x, CallbackInfo ci) {
        ci.cancel();
    }

    // 3. Убираем цифру уровня
    @Inject(method = "renderExperienceLevel", at = @At("HEAD"), cancellable = true)
    private void hideExperienceLevel(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        ci.cancel();
    }

    // 4. Опускаем сердечки ХП и броню на 6 пикселей вниз (в 1.21.1 метод называется renderHealthLevel)
    @Inject(method = "renderHealthLevel", at = @At("HEAD"))
    private void moveHealthDown(GuiGraphics guiGraphics, CallbackInfo ci) {
        this.leftHeight -= 6;
        this.rightHeight -= 6;
    }
}
