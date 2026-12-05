package com.praporvito.thebrokenscriptremaked.client.window;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.fml.loading.FMLPaths;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class OldTitleScreen extends Screen {
    private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("textures/gui/options_background.png");
    private static final ResourceLocation LOGO = ResourceLocation.withDefaultNamespace("textures/gui/title/minecraft.png");

    private static final List<String> SPLASHES = new ArrayList<>();
    private static final Random RANDOM = new Random();

    // СТАТИЧЕСКАЯ переменная, чтобы сплэш не менялся при переоткрытии меню
    private static String currentSplash = null;

    public OldTitleScreen() {
        super(Component.literal("Minecraft Alpha v1.0.15"));
    }

    @Override
    protected void init() {
        super.init();
        long windowHandle = Minecraft.getInstance().getWindow().getWindow();
        GLFW.glfwSetWindowTitle(windowHandle, "Minecraft Alpha v1.0.15");

        loadSplashes();
        // Выбираем сплэш ТОЛЬКО если он еще не выбран (первый запуск)
        if (currentSplash == null && !SPLASHES.isEmpty()) {
            currentSplash = SPLASHES.get(RANDOM.nextInt(SPLASHES.size()));
        }

        int centerX = this.width / 2;
        int startY = this.height / 4 + 48;

        this.addRenderableWidget(Button.builder(Component.literal("Singleplayer"), b -> {
            Minecraft.getInstance().setScreen(new OldSelectWorldScreen());
        }).bounds(centerX - 100, startY, 200, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Multiplayer"), b -> {
            Minecraft.getInstance().setScreen(new OldDirectConnectScreen());
        }).bounds(centerX - 100, startY + 24, 200, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Play tutorial level"), b -> {})
                .bounds(centerX - 100, startY + 48, 200, 20).build()).active = false;

        this.addRenderableWidget(Button.builder(Component.literal("Options..."), b -> {
            Minecraft.getInstance().setScreen(new OldOptionsScreen(this));
        }).bounds(centerX - 100, startY + 72, 200, 20).build());
    }

    private void loadSplashes() {
        if (!SPLASHES.isEmpty()) return;

        Path splashPath = FMLPaths.CONFIGDIR.get().resolve("splashes.txt");

        if (!Files.exists(splashPath)) {
            try {
                Files.createDirectories(splashPath.getParent());
                Files.writeString(splashPath,
                        "Fresh!\n" +
                                "Alpha!\n" +
                                "100% pure!\n" +
                                "Made by Mojang!\n" +
                                "Also try Minecraft!\n" +
                                "Dungeons & Dragons!\n" +
                                "Contains no sugar!\n" +
                                "Not an April Fools joke!\n"
                );
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        try {
            SPLASHES.addAll(Files.readAllLines(splashPath));
            SPLASHES.removeIf(String::isBlank);
        } catch (IOException e) {
            e.printStackTrace();
        }

        if (SPLASHES.isEmpty()) {
            SPLASHES.add("Fresh!");
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // 1. Затемненный фон
        int tileSize = 32;
        for (int x = 0; x < this.width; x += tileSize) {
            for (int y = 0; y < this.height; y += tileSize) {
                guiGraphics.blit(BACKGROUND, x, y, 0, 0, tileSize, tileSize, 16, 16);
            }
        }
        guiGraphics.fill(0, 0, this.width, this.height, 0x99101010);

        // 2. Логотип
        float logoScale = 0.2816F;
        int finalWidth = (int)(973 * logoScale);
        int finalHeight = (int)(149 * logoScale);

        int logoX = (this.width - finalWidth) / 2;
        int logoY = 30;

        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(logoX, logoY, 0.0F);
        guiGraphics.pose().scale(logoScale, logoScale, 1.0F);
        guiGraphics.blit(LOGO, 0, 0, 0, 0, 973, 149, 973, 149);
        guiGraphics.pose().popPose();

        // 3. Сплэш
        float f = 1.8F - Mth.abs(Mth.sin((float)(Util.getMillis() % 1000L) / 1000.0F * ((float)Math.PI * 2F)) * 0.1F);
        f = f * 100.0F / (float)(this.font.width(currentSplash) + 32);

        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate((float)this.width / 2.0F + 115.0F, 55.0F, 0.0F);
        guiGraphics.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-20.0F));
        guiGraphics.pose().scale(f, f, f);
        guiGraphics.drawCenteredString(this.font, currentSplash, 0, -8, 0xFFFF00);
        guiGraphics.pose().popPose();

        // 4. Кнопки
        super.render(guiGraphics, mouseX, mouseY, partialTick);

        // 5. Память
        Runtime runtime = Runtime.getRuntime();
        long maxMemory = runtime.maxMemory();
        long totalMemory = runtime.totalMemory();
        long freeMemory = runtime.freeMemory();
        long usedMemory = totalMemory - freeMemory;

        String freeMemText = String.format("Free memory: %d%% of %dMB", (int)((maxMemory - usedMemory) * 100 / maxMemory), maxMemory / 1024 / 1024);
        String allocMemText = String.format("Allocated memory: %d%% (%dMB)", (int)(usedMemory * 100 / maxMemory), usedMemory / 1024 / 1024);

        guiGraphics.drawString(this.font, freeMemText, this.width - this.font.width(freeMemText) - 2, 2, 0xA0A0A0, true);
        guiGraphics.drawString(this.font, allocMemText, this.width - this.font.width(allocMemText) - 2, 12, 0xA0A0A0, true);

        // 6. Копирайт
        String copyright = "Copyright Mojang AB. Do not distribute!";
        guiGraphics.drawString(this.font, copyright, this.width - this.font.width(copyright) - 2, this.height - 10, 0xFFFFFF, true);
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {}
}