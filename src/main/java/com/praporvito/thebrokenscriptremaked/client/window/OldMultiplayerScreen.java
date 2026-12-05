package com.praporvito.thebrokenscriptremaked.client.window;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;

public class OldMultiplayerScreen extends Screen {
    private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("textures/gui/options_background.png");

    public OldMultiplayerScreen() {
        super(Component.literal("Сетевая игра"));
    }

    @Override
    protected void init() {
        super.init();
        GLFW.glfwSetWindowTitle(Minecraft.getInstance().getWindow().getWindow(), "Minecraft 1.1");
        int centerX = this.width / 2;

        // В 1.1 тут был список серверов, а ниже кнопки
        this.addRenderableWidget(Button.builder(Component.literal("Прямое подключение"), b -> {
            Minecraft.getInstance().setScreen(new OldDirectConnectScreen());
        }).bounds(centerX - 100, this.height / 4 + 40, 200, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Отмена"), b -> {
            Minecraft.getInstance().setScreen(new OldTitleScreen());
        }).bounds(centerX - 100, this.height - 28, 200, 20).build());
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        int tileSize = 16;
        for (int x = 0; x < this.width; x += tileSize) {
            for (int y = 0; y < this.height; y += tileSize) {
                guiGraphics.blit(BACKGROUND, x, y, 0, 0, tileSize, tileSize, 16, 16);
            }
        }
        guiGraphics.fill(0, 0, this.width, this.height, 0xAA101010);

        super.render(guiGraphics, mouseX, mouseY, partialTick);
        guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, 20, 0xFFFFFF);
    }
}