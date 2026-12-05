package com.praporvito.thebrokenscriptremaked.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelLoadingScreen.class)
public class LevelLoadingScreenMixin {

    @Unique
    private static final ResourceLocation tbs$background = ResourceLocation.withDefaultNamespace("textures/gui/options_background.png");

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void renderOldWorldLoading(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        int width = mc.getWindow().getGuiScaledWidth();
        int height = mc.getWindow().getGuiScaledHeight();

        // 1. Грязевой фон
        int tileSize = 16;
        for (int x = 0; x < width; x += tileSize) {
            for (int y = 0; y < height; y += tileSize) {
                guiGraphics.blit(tbs$background, x, y, 0, 0, tileSize, tileSize, 16, 16);
            }
        }

        // 2. Затемнение
        guiGraphics.fill(0, 0, width, height, 0xAA101010);

        // 3. Текст
        Component text = Component.literal("Building terrain");
        guiGraphics.drawCenteredString(mc.font, text, width / 2, height / 2 - 10, 0xFFFFFF);

        // 4. Полоса загрузки (Анимированная, так как поля progress больше нет)
        int barWidth = 200;
        int barHeight = 2;
        int barX = width / 2 - barWidth / 2;
        int barY = height / 2 + 5;

        guiGraphics.fill(barX, barY, barX + barWidth, barY + barHeight, 0xFF555555);

        // Синусоидальная анимация заполнения
        double time = System.currentTimeMillis() / 1000.0;
        float fakeProgress = (float) (Math.sin(time * 2.0) * 0.5 + 0.5);
        guiGraphics.fill(barX, barY, barX + (int)(barWidth * fakeProgress), barY + barHeight, 0xFF80FF80);

        ci.cancel();
    }
}