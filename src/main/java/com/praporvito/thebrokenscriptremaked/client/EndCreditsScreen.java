package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class EndCreditsScreen extends Screen {
    private float scrollProgress = 0.0F;
    private final List<String> creditLines = new ArrayList<>();
    private int totalLinesHeight = 0;
    private final int scrollSpeed = 1; // Скорость прокрутки
    private final Random random = new Random();
    private SoundInstance creditsSoundInstance;

    public EndCreditsScreen() {
        super(Component.literal("End Credits"));
    }

    @Override
    protected void init() {
        this.clearWidgets();
        creditLines.clear();

        // --- НАЧАЛО ТИТРОВ ---
        creditLines.add("§lTHE BROKEN SCRIPT: REMAKED");
        creditLines.add("");
        creditLines.add("");

        // Разработчики
        creditLines.add("§6[ LEAD DEVELOPERS ]");
        creditLines.add("PraporVito");
        creditLines.add("More than 4 different AIs");
        creditLines.add("");
        creditLines.add("");

        // Лорная часть: Память о сервере и сущностях
        creditLines.add("§7[ THE WORLD THEY BUILT ]");
        creditLines.add("§c§kWORLD2 - Connection Terminated");
        creditLines.add("");
        creditLines.add("§8[ Blackout Clan ]");
        creditLines.add("§c§k__Blackout__ (Logged off permanently)");
        creditLines.add("§c§kOVERLORD");
        creditLines.add("catfish12");
        creditLines.add("");
        creditLines.add("§c§k[ xXram2dieXx Clan ]");
        creditLines.add("xXram2dieXx (Record 15)");
        creditLines.add("§c§kDyeXD412 (Corrupted)");
        creditLines.add("§c§kWHYERS4");
        creditLines.add("");
        creditLines.add("");

        // Происхождение Коррупции
        creditLines.add("§5[ Th-e-e-e-e VOID MANIFESTATION ]");
        creditLines.add("ERR_Hubble_Space_Telescope_Incident_2010");
        creditLines.add("ERR_spectrum_12 environment detected.");
        creditLines.add("");
        creditLines.add("§dERR_Captured Entities:");
        creditLines.add("BOBICK. . . . . . . . . .ONLINE");
        creditLines.add("Null. . . . . . . . . . ONLINE");
        creditLines.add("ERR_М-М-Ихаи-Л-Л. . . . UNSTABLE");
        creditLines.add("The Server End . . . . . STABLE");
        creditLines.add("INT-T-TEGRIT-Y-Y . . . . AWARE");
        creditLines.add("");
        creditLines.add("");

        // Финал и поглощение системы
        creditLines.add("§4INTEGRITY_OS v1.1");
        creditLines.add("The script cannot be fixed.");
        creditLines.add("The world has been successfully rewritten.");
        creditLines.add("You are now a part of the system.");
        creditLines.add("");
        creditLines.add("§c§kERR_INTEGRITY_OVERFLOW");
        creditLines.add("§4Th-e-e-e-e re-s-st i-is s-si-lence...");
        creditLines.add("");
        creditLines.add("");
        creditLines.add("§8Thank you for playing.");
        creditLines.add("");
        creditLines.add("");

        // Ассеты и Внешние Архивы
        creditLines.add("§8[ RETRIEVED ASSETS ]");
        creditLines.add("§8Audio: 'Instability V1' by LOV3M1ST");
        creditLines.add("§8Source: YouTube / LOV3M1ST");
        creditLines.add("§8Integrity Models & Textures: Derived from §4'Spectrum 11'");
        creditLines.add("§8Михаил Skin: Thanks to Михаил");
        creditLines.add("");

        // Анализ Системы: Тестирование Ядра
        creditLines.add("§2[ ALPHA TESTERS ]");
        creditLines.add("§aSubject_01: §fPraporVito");
        creditLines.add("§7[STATUS: §6CORE OPERATOR §7/ §cSTRESS IMMUNE§7]");
        creditLines.add("§8-> Core mechanics stabilized. No more rewrites.");
        creditLines.add("");
        creditLines.add("§aSubject_02: §fМихаил §8(§2MNUUA_KOPOCT§8)");
        creditLines.add("§7[STATUS: §c§kERR_UNSTABLE §7/ §4CORRUPTED§7]");
        creditLines.add("§8-> Linked directly to 'ERR_М-М-Ихаи-Л-Л'. Data fragment saved.");
        creditLines.add("");
        creditLines.add("§aSubject_03: §fМихаил §8(§2_Dark_Sider_§8)");
        creditLines.add("§7[STATUS: §c§kERR_UNSTABLE §7/ §4CORRUPTED§7]");
        creditLines.add("§8-> Linked directly to 'Err__DA-r-rk_S-Sider'. Data fragment saved.");
        creditLines.add("");
        creditLines.add("");


        // Считаем высоту (14 пикселей на строку для лучшего отступа)
        this.totalLinesHeight = this.creditLines.size() * 14;

        // --- ВОСПРОИЗВЕДЕНИЕ МУЗЫКИ ТИТРОВ ---
        if (this.creditsSoundInstance == null) {
            // Принудительно глушим ванильный фоновый звук
            Minecraft.getInstance().getMusicManager().stopPlaying();

            // Создаем звуковой инстанс из нашего DeferredHolder-регистратора
            this.creditsSoundInstance = SimpleSoundInstance.forUI(ModSounds.CREDITS_MUSIC.get(), 1.0F, 1.0F);
            Minecraft.getInstance().getSoundManager().play(this.creditsSoundInstance);
        }
    }

    @Override
    public void tick() {
        super.tick();
        // Медленная прокрутка вверх
        this.scrollProgress += 0.4F * scrollSpeed;

        // Финал: Когда весь текст уехал за верхнюю границу
        if (this.scrollProgress > (float)(this.totalLinesHeight + this.height)) {
            // Перед вызовом исключения принудительно останавливаем звук
            if (this.creditsSoundInstance != null) {
                Minecraft.getInstance().getSoundManager().stop(this.creditsSoundInstance);
            }
            // Истинный краш хоррор-мода
            throw new RuntimeException("INTEGRITY_OVERFLOW: System rewritten by PraporVito code engine.");
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Абсолютно черный фон
        guiGraphics.fill(0, 0, this.width, this.height, 0xFF000000);

        int centerX = this.width / 2;
        float currentY = (float)this.height - this.scrollProgress;

        // Эффект глитча и тряски интерфейса под конец титров
        int shakeX = 0;
        int shakeY = 0;
        if (scrollProgress > (this.totalLinesHeight * 0.6F) && random.nextFloat() < 0.2F) {
            shakeX = random.nextInt(7) - 3; // Сильная тряска по оси X
            shakeY = random.nextInt(3) - 1;
        }

        // Рендерим каждую строчку титров
        for (String line : this.creditLines) {
            if (currentY > -14.0F && currentY < (float)(this.height)) {
                int lineOffsetX = shakeX;

                // Финальные забагованные строки дрожат сильнее остальных
                if ((line.contains("Th-e-e-e-e") || line.contains("ERR_")) && random.nextFloat() < 0.4F) {
                    lineOffsetX += random.nextInt(13) - 6;
                }

                guiGraphics.drawCenteredString(this.font, line, centerX + lineOffsetX, (int)currentY + shakeY, 0xFFFFFF);
            }
            currentY += 14.0F; // Шаг между строками
        }
    }

    // Если экран по какой-то причине закрывается программно, глушим поток
    @Override
    public void onClose() {
        if (this.creditsSoundInstance != null) {
            Minecraft.getInstance().getSoundManager().stop(this.creditsSoundInstance);
        }
        super.onClose();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            return true; // Полностью блокируем клавишу ESC
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
