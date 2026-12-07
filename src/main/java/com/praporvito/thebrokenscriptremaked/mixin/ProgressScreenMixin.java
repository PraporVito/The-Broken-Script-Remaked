package com.praporvito.thebrokenscriptremaked.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ProgressScreen.class)
public abstract class ProgressScreenMixin extends Screen {

    @Unique
    private static final ResourceLocation TBS_DIRT_BG =
            ResourceLocation.withDefaultNamespace("textures/gui/options_background.png");

    protected ProgressScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void tbsr$renderAlphaProgress(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        int width = mc.getWindow().getGuiScaledWidth();
        int height = mc.getWindow().getGuiScaledHeight();

        int tileSize = 16;
        for (int x = 0; x < width; x += tileSize) {
            for (int y = 0; y < height; y += tileSize) {
                guiGraphics.blit(TBS_DIRT_BG, x, y, 0, 0, tileSize, tileSize, 16, 16);
            }
        }
        guiGraphics.fill(0, 0, width, height, 0xAA101010);

        guiGraphics.drawCenteredString(mc.font, "Loading level", width / 2, height / 2 - 10, 0xFFFFFF);

        ci.cancel();
    }
}
