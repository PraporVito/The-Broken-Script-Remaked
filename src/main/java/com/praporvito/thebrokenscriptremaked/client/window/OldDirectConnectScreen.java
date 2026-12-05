package com.praporvito.thebrokenscriptremaked.client.window;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;

public class OldDirectConnectScreen extends Screen {
    private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("textures/gui/options_background.png");
    private EditBox ipField;

    public OldDirectConnectScreen() {
        super(Component.literal("Play Multiplayer"));
    }

    @Override
    protected void init() {
        super.init();
        GLFW.glfwSetWindowTitle(Minecraft.getInstance().getWindow().getWindow(), "Minecraft Alpha v1.0.15");
        int centerX = this.width / 2;

        // Поле пустое по умолчанию
        this.ipField = new EditBox(this.font, centerX - 100, this.height / 2 - 20, 200, 20, Component.literal("IP"));
        this.addRenderableWidget(this.ipField);

        this.addRenderableWidget(Button.builder(Component.literal("Connect"), b -> {
            String ip = this.ipField.getValue().trim();
            if (!ip.isEmpty()) {
                ServerAddress address = ServerAddress.parseString(ip);
                ServerData serverData = new ServerData("Server", ip, ServerData.Type.OTHER);
                ConnectScreen.startConnecting(this, Minecraft.getInstance(), address, serverData, false, null);
            }
        }).bounds(centerX - 100, this.height / 2 + 10, 200, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> {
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

        int centerX = this.width / 2;
        // Серый текст
        guiGraphics.drawCenteredString(this.font, this.title, centerX, 20, 0xFFFFFF);
        guiGraphics.drawCenteredString(this.font, "Minecraft Multiplayer is currently not finished, but there", centerX, 40, 0xA0A0A0);
        guiGraphics.drawCenteredString(this.font, "is some buggy early testing going on.", centerX, 50, 0xA0A0A0);
        guiGraphics.drawCenteredString(this.font, "Enter the IP of a server to connect to it:", centerX, 70, 0xA0A0A0);
    }
}