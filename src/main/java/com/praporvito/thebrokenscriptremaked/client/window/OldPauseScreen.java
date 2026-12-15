package com.praporvito.thebrokenscriptremaked.client.window;

import com.praporvito.thebrokenscriptremaked.client.EventMenuHandler;
import com.praporvito.thebrokenscriptremaked.entity.CircuitEntity;
import com.praporvito.thebrokenscriptremaked.entity.DisruptEntity;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.lwjgl.glfw.GLFW;

public class OldPauseScreen extends Screen {
    private Button resumeButton;
    private Button exitButton;
    private Button optionsButton;

    private int resumeBaseX;
    private int resumeBaseY;
    private int exitBaseX;
    private int exitBaseY;
    private int optionsBaseX;
    private int optionsBaseY;

    private static final String NORMAL_TITLE = "Game paused";
    private static final String LOCKED_TITLE = "Game §4§kP§r§8a§5§k§lu§r§7s§0§ke§r§cd";

    public OldPauseScreen() {
        super(Component.literal(NORMAL_TITLE));
    }

    @Override
    protected void init() {
        super.init();

        long windowHandle = Minecraft.getInstance().getWindow().getWindow();
        GLFW.glfwSetWindowTitle(windowHandle, "Minecraft Alpha v1.0.15");

        int centerX = this.width / 2;
        int startY = this.height / 4 + 8;

        // 1. Вернуться в игру
        this.resumeButton = this.addRenderableWidget(Button.builder(Component.literal("Back to game"), b -> {
            Minecraft.getInstance().setScreen(null);
        }).bounds(centerX - 100, startY, 200, 20).build());
        this.resumeBaseX = this.resumeButton.getX();
        this.resumeBaseY = this.resumeButton.getY();

        // 2. Сохранить и выйти в меню (заблокировано во время погони/атаки сущностей)
        this.exitButton = this.addRenderableWidget(Button.builder(Component.literal("Save and quit to title"), b -> {
            if (isPauseLocked()) {
                return;
            }
            if (Minecraft.getInstance().level != null) {
                Minecraft.getInstance().level.disconnect();
            }
            Minecraft.getInstance().disconnect();
            Minecraft.getInstance().setScreen(new OldTitleScreen());
        }).bounds(centerX - 100, startY + 24, 200, 20).build());
        this.exitBaseX = this.exitButton.getX();
        this.exitBaseY = this.exitButton.getY();

        // 3. Настройки
        this.optionsButton = this.addRenderableWidget(Button.builder(Component.literal("Options..."), b -> {
            Minecraft.getInstance().setScreen(new OptionsScreen(this, Minecraft.getInstance().options));
        }).bounds(centerX - 100, startY + 48, 200, 20).build());
        this.optionsBaseX = this.optionsButton.getX();
        this.optionsBaseY = this.optionsButton.getY();
    }

    public boolean isExitButton(GuiEventListener widget) {
        return widget == this.exitButton;
    }

    public static boolean isPauseLocked() {
        if (EventMenuHandler.isMenuLocked()) {
            return true;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return false;
        }

        for (Entity entity : mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(128.0))) {
            if (entity instanceof DisruptEntity disrupt) {
                int state = disrupt.getAiState();
                if (state == DisruptEntity.STATE_ANGRY || state == DisruptEntity.STATE_CHASE) {
                    return true;
                }
            } else if (entity instanceof CircuitEntity circuit) {
                int state = circuit.getAiState();
                if (state == CircuitEntity.STATE_ANGRY || circuit.isChasing()) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        boolean locked = isPauseLocked();
        float time = (Util.getMillis() % 100000L) / 1000.0F;

        if (this.resumeButton != null) {
            this.resumeButton.setMessage(Component.literal(locked ? "NO WAY OUT" : "Back to game"));
        }
        if (this.exitButton != null) {
            this.exitButton.setMessage(Component.literal(locked ? "YOU WILL BECOME ONE OF US" : "Save and quit to title"));
        }
        if (this.optionsButton != null) {
            this.optionsButton.setMessage(Component.literal(locked ? "STOP" : "Options..."));
        }

        // Дёргаются только кнопки, фон и остальной экран стоят на месте.
        applyShake(this.resumeButton, this.resumeBaseX, this.resumeBaseY, locked, time, 0.0F);
        applyShake(this.exitButton, this.exitBaseX, this.exitBaseY, locked, time, 1.7F);
        applyShake(this.optionsButton, this.optionsBaseX, this.optionsBaseY, locked, time, 3.4F);

        // Просто затемняем игру (как в Альфе), землю не рисуем!
        guiGraphics.fill(0, 0, this.width, this.height, 0x99101010);

        super.render(guiGraphics, mouseX, mouseY, partialTick);

        // Заголовок тоже дёргается, но отдельно от кнопок.
        float titleX = this.width / 2.0F;
        float titleY = 40.0F;
        if (locked) {
            titleX += Mth.sin(time * 80.0F) * 6.0F + Mth.sin(time * 53.0F) * 2.0F;
            titleY += Mth.cos(time * 97.0F) * 5.0F + Mth.cos(time * 61.0F) * 2.0F;
        }
        Component title = Component.literal(locked ? LOCKED_TITLE : NORMAL_TITLE);
        guiGraphics.drawCenteredString(this.font, title, (int) titleX, (int) titleY, 0xFFFFFF);
    }

    private static void applyShake(Button button, int baseX, int baseY, boolean locked, float time, float phase) {
        if (button == null) {
            return;
        }

        if (locked) {
            float offsetX = Mth.sin(time * 70.0F + phase) * 4.0F
                    + Mth.sin(time * 113.0F + phase) * 1.5F;
            float offsetY = Mth.cos(time * 91.0F + phase * 1.3F) * 3.5F
                    + Mth.cos(time * 47.0F + phase) * 1.0F;

            button.setX(baseX + Math.round(offsetX));
            button.setY(baseY + Math.round(offsetY));
        } else {
            button.setX(baseX);
            button.setY(baseY);
        }
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Отключаем ванильный размытый фон, чтобы видеть игру
    }
}
