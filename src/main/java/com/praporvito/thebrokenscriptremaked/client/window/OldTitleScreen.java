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

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

public class OldTitleScreen extends Screen {
    private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("textures/gui/options_background.png");
    private static final ResourceLocation LOGO = ResourceLocation.withDefaultNamespace("textures/gui/title/minecraft.png");
    private static final ResourceLocation ALPHA_SPLASHES = ResourceLocation.fromNamespaceAndPath(
            "thebrokenscriptremaked", "texts/alpha_splashes.txt");

    private static final List<String> SPLASHES = new ArrayList<>();
    private static final Random RANDOM = new Random();

    // Старый автосгенерированный список, который нужно заменить на полный альфа-список
    private static final Set<String> LEGACY_DEFAULT_SPLASHES = Set.of(
            "fresh!", "alpha!", "100% pure!", "made by mojang!", "also try minecraft!",
            "dungeons & dragons!", "contains no sugar!", "not an april fools joke!"
    );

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

        // В Alpha между "Play tutorial level" и "Options..." дополнительный отступ 12 пикселей
        this.addRenderableWidget(Button.builder(Component.literal("Options..."), b -> {
            Minecraft.getInstance().setScreen(new OldOptionsScreen(this));
        }).bounds(centerX - 100, startY + 72 + 12, 200, 20).build());
    }

    private static List<String> readAlphaSplashes() {
        List<String> lines = new ArrayList<>();
        try (InputStream stream = OldTitleScreen.class.getResourceAsStream(
                "/assets/thebrokenscriptremaked/texts/alpha_splashes.txt")) {
            if (stream != null) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (!line.isBlank()) {
                            lines.add(line);
                        }
                    }
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        if (lines.isEmpty()) {
            lines.add("Freaky!");
        }
        return lines;
    }

    private void loadSplashes() {
        if (!SPLASHES.isEmpty()) return;

        Path splashPath = FMLPaths.CONFIGDIR.get().resolve("splashes.txt");
        List<String> existing = new ArrayList<>();
        if (Files.exists(splashPath)) {
            try {
                for (String line : Files.readAllLines(splashPath, StandardCharsets.UTF_8)) {
                    if (!line.isBlank()) {
                        existing.add(line);
                    }
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        boolean legacy = existing.isEmpty();
        if (!legacy) {
            legacy = true;
            for (String line : existing) {
                if (!LEGACY_DEFAULT_SPLASHES.contains(line.trim().toLowerCase(Locale.ROOT))) {
                    legacy = false;
                    break;
                }
            }
        }

        if (legacy) {
            // Пишем полный список сплэшей Alpha 1.0.15 (включая "Freaky!")
            List<String> alphaSplashes = readAlphaSplashes();
            try {
                Files.createDirectories(splashPath.getParent());
                Files.write(splashPath, alphaSplashes, StandardCharsets.UTF_8);
            } catch (IOException e) {
                e.printStackTrace();
            }
            SPLASHES.addAll(alphaSplashes);
        } else {
            SPLASHES.addAll(existing);
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // 1. Фон: текстура земли плиткой 32x32, затемнённая в 4 раза (как drawDefaultBackground в Alpha)
        int tileSize = 32;
        guiGraphics.setColor(0.25F, 0.25F, 0.25F, 1.0F);
        for (int x = 0; x < this.width; x += tileSize) {
            for (int y = 0; y < this.height; y += tileSize) {
                guiGraphics.blit(BACKGROUND, x, y, tileSize, tileSize, 0.0F, 0.0F, 16, 16, 16, 16);
            }
        }
        guiGraphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);

        // 2. Логотип: вырезаем сам логотип из текстуры и рисуем 274x42 (как в Alpha)
        // В текстуре 1024x256 содержимое логотипа занимает область (65, 0) - (957, 138)
        final int logoSrcX = 65;
        final int logoSrcY = 0;
        final int logoSrcWidth = 892;
        final int logoSrcHeight = 138;
        final int logoWidth = 274;
        final int logoHeight = 42;

        int logoX = (this.width - logoWidth) / 2;
        int logoY = 30;

        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(logoX, logoY, 0.0F);
        guiGraphics.pose().scale((float) logoWidth / logoSrcWidth, (float) logoHeight / logoSrcHeight, 1.0F);
        guiGraphics.blit(LOGO, 0, 0, logoSrcWidth, logoSrcHeight,
                logoSrcX, logoSrcY, logoSrcWidth, logoSrcHeight, 1024, 256);
        guiGraphics.pose().popPose();

        // 3. Сплэш (позиция и тень как в Alpha: width/2 + 90, 70)
        if (currentSplash != null) {
            float f = 1.8F - Mth.abs(Mth.sin((float) (Util.getMillis() % 1000L) / 1000.0F * ((float) Math.PI * 2F)) * 0.1F);
            f = f * 100.0F / (float) (this.font.width(currentSplash) + 32);

            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate((float) this.width / 2.0F + 90.0F, 70.0F, 0.0F);
            guiGraphics.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(-20.0F));
            guiGraphics.pose().scale(f, f, 1.0F);
            int shadowColor = (0xFFFF00 & 0xFCFCFC) >> 2;
            guiGraphics.drawCenteredString(this.font, currentSplash, 1, -7, shadowColor);
            guiGraphics.drawCenteredString(this.font, currentSplash, 0, -8, 0xFFFF00);
            guiGraphics.pose().popPose();
        }

        // 4. Кнопки
        super.render(guiGraphics, mouseX, mouseY, partialTick);

        // 5. Память
        Runtime runtime = Runtime.getRuntime();
        long maxMemory = runtime.maxMemory();
        long totalMemory = runtime.totalMemory();
        long freeMemory = runtime.freeMemory();
        long usedMemory = totalMemory - freeMemory;

        String freeMemText = String.format("Free memory: %d%% of %dMB", (int) ((maxMemory - usedMemory) * 100 / maxMemory), maxMemory / 1024 / 1024);
        String allocMemText = String.format("Allocated memory: %d%% (%dMB)", (int) (usedMemory * 100 / maxMemory), usedMemory / 1024 / 1024);

        guiGraphics.drawString(this.font, freeMemText, this.width - this.font.width(freeMemText) - 2, 2, 0xA0A0A0, true);
        guiGraphics.drawString(this.font, allocMemText, this.width - this.font.width(allocMemText) - 2, 12, 0xA0A0A0, true);

        // 6. Копирайт
        String copyright = "Copyright Mojang Specifications. Do not distribute.";
        guiGraphics.drawString(this.font, copyright, this.width - this.font.width(copyright) - 2, this.height - 10, 0xFFFFFF, true);
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {}
}
