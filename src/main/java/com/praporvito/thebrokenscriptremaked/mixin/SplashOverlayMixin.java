package com.praporvito.thebrokenscriptremaked.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LoadingOverlay.class)
public class SplashOverlayMixin {

    private static final ResourceLocation MOJANG_LOGO = ResourceLocation.withDefaultNamespace("textures/gui/title/mojang.png");

    // Убрали cancellable = true и поставили RETURN, чтобы игра сама завершила загрузку
    @Inject(method = "render", at = @At("RETURN"))
    private void renderPureMojangSplash(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        int width = mc.getWindow().getGuiScaledWidth();
        int height = mc.getWindow().getGuiScaledHeight();

        guiGraphics.fill(0, 0, width, height, 0xFF373363);

        // Рисуем логотип Mojang
        int logoSize = 128;
        int x = (width - logoSize) / 2;
        int y = (height - logoSize) / 2;
        guiGraphics.blit(MOJANG_LOGO, x, y, 0, 0, logoSize, logoSize, 128, 128);
    }
}