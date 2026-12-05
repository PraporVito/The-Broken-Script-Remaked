package com.praporvito.thebrokenscriptremaked.client.window;

import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import org.lwjgl.glfw.GLFW;

public class OldOptionsScreen extends Screen {
    private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("textures/gui/options_background.png");
    private final Screen parent;

    public OldOptionsScreen(Screen parent) {
        super(Component.literal("Options"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        GLFW.glfwSetWindowTitle(Minecraft.getInstance().getWindow().getWindow(), "Minecraft Alpha v1.0.15");

        int centerX = this.width / 2;
        int startY = this.height / 6;

        int colLeft = centerX - 155;
        int colRight = centerX + 5;
        int w = 150;
        int h = 20;
        int gap = 24;

        var options = Minecraft.getInstance().options;

        // --- ЛЕВЫЙ СТОЛБЕЦ ---
        // Музыка
        this.addRenderableWidget(CycleButton.builder((Boolean val) -> Component.literal(val ? "ON" : "OFF"))
                .withValues(true, false).withInitialValue(options.getSoundSourceOptionInstance(SoundSource.MUSIC).get() > 0.0)
                .create(colLeft, startY, w, h, Component.literal("Music"), (btn, val) -> options.getSoundSourceOptionInstance(SoundSource.MUSIC).set(val ? 1.0 : 0.0)));

        // Инверсия мыши
        this.addRenderableWidget(CycleButton.builder((Boolean val) -> Component.literal(val ? "ON" : "OFF"))
                .withValues(false, true).withInitialValue(options.invertYMouse().get())
                .create(colLeft, startY + gap, w, h, Component.literal("Invert mouse"), (btn, val) -> options.invertYMouse().set(val)));

        // Дальность прорисовки
        this.addRenderableWidget(CycleButton.builder((Integer val) -> {
                    String text = switch (val) {
                        case 2 -> "Tiny";
                        case 4 -> "Short";
                        case 8 -> "Normal";
                        default -> "Far";
                    };
                    return Component.literal(text);
                }).withValues(2, 4, 8, 12).withInitialValue(options.renderDistance().get())
                .create(colLeft, startY + gap * 2, w, h, Component.literal("Render distance"), (btn, val) -> options.renderDistance().set(val)));

        // 3D Anaglyph (Кнопка-заглушка для олдскульного вида, так как в 1.21.1 эффекта нет)
        this.addRenderableWidget(CycleButton.builder((Boolean val) -> Component.literal(val ? "ON" : "OFF"))
                .withValues(false, true).withInitialValue(false)
                .create(colLeft, startY + gap * 3, w, h, Component.literal("3d anaglyph"), (btn, val) -> {}));

        // Сложность (через сервер)
        Difficulty currentDifficulty = Minecraft.getInstance().level != null
                ? Minecraft.getInstance().level.getDifficulty()
                : Difficulty.NORMAL;

        this.addRenderableWidget(CycleButton.builder((Integer val) -> {
                    String text = switch (val) {
                        case 0 -> "Peaceful";
                        case 1 -> "Easy";
                        case 2 -> "Normal";
                        default -> "Hard";
                    };
                    return Component.literal(text);
                }).withValues(0, 1, 2, 3).withInitialValue(currentDifficulty.getId())
                .create(colLeft, startY + gap * 4, w, h, Component.literal("Difficulty"), (CycleButton<Integer> btn, Integer val) -> {
                    var server = Minecraft.getInstance().getSingleplayerServer();
                    if (server != null) {
                        server.setDifficulty(Difficulty.byId(val), true);
                    }
                }));


        // --- ПРАВЫЙ СТОЛБЕЦ ---
        // Общий звук
        this.addRenderableWidget(CycleButton.builder((Boolean val) -> Component.literal(val ? "ON" : "OFF"))
                .withValues(true, false).withInitialValue(options.getSoundSourceOptionInstance(SoundSource.MASTER).get() > 0.0)
                .create(colRight, startY, w, h, Component.literal("Sound"), (btn, val) -> options.getSoundSourceOptionInstance(SoundSource.MASTER).set(val ? 1.0 : 0.0)));

        // Показ FPS (в 1.21.1 нельзя переключить из меню без доступа к приватным полям, оставляем пустым)
        this.addRenderableWidget(CycleButton.builder((Boolean val) -> Component.literal(val ? "ON" : "OFF"))
                .withValues(false, true).withInitialValue(false)
                .create(colRight, startY + gap, w, h, Component.literal("Show FPS"), (btn, val) -> {}));

        // Покачивание камеры
        this.addRenderableWidget(CycleButton.builder((Boolean val) -> Component.literal(val ? "ON" : "OFF"))
                .withValues(true, false).withInitialValue(options.bobView().get())
                .create(colRight, startY + gap * 2, w, h, Component.literal("View bobbing"), (btn, val) -> options.bobView().set(val)));

        // V-Sync
        this.addRenderableWidget(CycleButton.builder((Boolean val) -> Component.literal(val ? "ON" : "OFF"))
                .withValues(false, true).withInitialValue(options.enableVsync().get())
                .create(colRight, startY + gap * 3, w, h, Component.literal("Limit framerate"), (btn, val) -> options.enableVsync().set(val)));

        // Графика
        this.addRenderableWidget(CycleButton.builder((Boolean val) -> Component.literal(val ? "FANCY" : "FAST"))
                .withValues(true, false).withInitialValue(options.graphicsMode().get() == GraphicsStatus.FANCY)
                .create(colRight, startY + gap * 4, w, h, Component.literal("Graphics"), (btn, val) -> options.graphicsMode().set(val ? GraphicsStatus.FANCY : GraphicsStatus.FAST)));


        // --- НИЖНИЕ КНОПКИ ---
        this.addRenderableWidget(Button.builder(Component.literal("Controls..."), b -> {
            // Пока пусто
        }).bounds(centerX - 100, startY + gap * 5 + 10, 200, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> {
            Minecraft.getInstance().options.save();
            Minecraft.getInstance().setScreen(this.parent != null ? this.parent : new OldTitleScreen());
        }).bounds(centerX - 100, startY + gap * 6 + 10, 200, 20).build());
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