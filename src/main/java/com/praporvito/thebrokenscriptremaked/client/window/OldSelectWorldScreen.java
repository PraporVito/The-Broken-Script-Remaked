package com.praporvito.thebrokenscriptremaked.client.window;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelSummary;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class OldSelectWorldScreen extends Screen {
    private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("textures/gui/options_background.png");
    private final List<LevelSummary> worlds = new ArrayList<>();
    private final Button[] slotButtons = new Button[5];
    private Button playButton, deleteButton, cancelButton;
    private int selectedIndex = -1;

    public OldSelectWorldScreen() {
        super(Component.literal("Select world"));
    }

    @Override
    protected void init() {
        super.init();
        GLFW.glfwSetWindowTitle(Minecraft.getInstance().getWindow().getWindow(), "Minecraft Alpha v1.0.15");
        int centerX = this.width / 2;
        int startY = this.height / 4 + 8;

        for (int i = 0; i < 5; i++) {
            final int index = i;
            slotButtons[i] = Button.builder(Component.literal("- empty -"), b -> {
                if (index < this.worlds.size()) {
                    // Если мир есть — выделяем его
                    this.selectedIndex = index;
                } else {
                    // Если слот пустой — создаем НОВЫЙ уникальный мир
                    createWorldInstant();
                }
                this.updateButtons();
            }).bounds(centerX - 100, startY + i * 25, 200, 20).build();
            this.addRenderableWidget(slotButtons[i]);
        }

        // Кнопка "Играть"
        this.playButton = Button.builder(Component.literal("Play Selected World"), b -> {
            if (this.selectedIndex >= 0 && this.selectedIndex < this.worlds.size()) {
                this.minecraft.createWorldOpenFlows().openWorld(this.worlds.get(this.selectedIndex).getLevelId(), () -> this.minecraft.setScreen(this));
            }
        }).bounds(centerX - 154, this.height - 28, 150, 20).build();
        this.addRenderableWidget(this.playButton);

        // Кнопка "Удалить"
        this.deleteButton = Button.builder(Component.literal("Delete world..."), b -> {
            if (this.selectedIndex >= 0 && this.selectedIndex < this.worlds.size()) {
                LevelSummary summary = this.worlds.get(this.selectedIndex);
                this.minecraft.setScreen(new ConfirmScreen(
                        (result) -> {
                            if (result) {
                                try {
                                    var storageSource = this.minecraft.getLevelSource();
                                    try (var access = storageSource.validateAndCreateAccess(summary.getLevelId())) {
                                        access.deleteLevel();
                                    }
                                } catch (Exception e) { e.printStackTrace(); }
                            }
                            this.minecraft.setScreen(new OldSelectWorldScreen());
                        },
                        Component.literal("Delete world?"),
                        Component.literal("Are you sure you want to delete '" + summary.getLevelName() + "'?")
                ));
            }
        }).bounds(centerX + 4, this.height - 28, 150, 20).build();
        this.addRenderableWidget(this.deleteButton);

        // Кнопка "Отмена" (в самом низу)
        this.cancelButton = Button.builder(Component.literal("Cancel"), b -> {
            this.minecraft.setScreen(new OldTitleScreen());
        }).bounds(centerX - 100, this.height - 52, 200, 20).build();
        this.addRenderableWidget(this.cancelButton);

        this.updateButtons();
        this.loadWorlds();
    }

    private void createWorldInstant() {
        String worldName = getNextWorldName();
        long seed = System.currentTimeMillis();

        GameRules gameRules = new GameRules();

        LevelSettings levelSettings = new LevelSettings(
                worldName,
                GameType.SURVIVAL,
                false,
                Difficulty.NORMAL,
                false,
                gameRules,
                WorldDataConfiguration.DEFAULT
        );
        this.minecraft.createWorldOpenFlows().createFreshLevel(
                worldName,
                levelSettings,
                new WorldOptions(seed, true, false),
                (RegistryAccess registryAccess) -> WorldPresets.createNormalWorldDimensions(registryAccess),
                this
        );
    }

    private String getNextWorldName() {
        String baseName = "World";
        int i = 1;
        while (true) {
            String name = baseName + " " + i; // всегда "World 1", "World 2"...
            boolean exists = false;
            for (LevelSummary summary : this.worlds) {
                if (summary.getLevelName().equalsIgnoreCase(name)) {
                    exists = true;
                    break;
                }
            }
            if (!exists) {
                return name;
            }
            i++;
        }
    }

    private void updateButtons() {
        boolean hasSelection = this.selectedIndex != -1;

        this.playButton.active = hasSelection;
        this.deleteButton.active = hasSelection;

        for (int i = 0; i < 5; i++) {
            if (i == this.selectedIndex) {
                slotButtons[i].setMessage(Component.literal("§e> " + slotButtons[i].getMessage().getString() + " <"));
            } else {
                String text = slotButtons[i].getMessage().getString().replace("§e> ", "").replace(" <", "");
                slotButtons[i].setMessage(Component.literal(text));
            }
        }
    }

    private void loadWorlds() {
        LevelStorageSource source = this.minecraft.getLevelSource();
        source.loadLevelSummaries(source.findLevelCandidates()).thenAcceptAsync(loadedWorlds -> {
            this.minecraft.execute(() -> {
                this.worlds.clear();
                this.worlds.addAll(loadedWorlds);
                this.worlds.sort((a, b) -> Long.compare(b.getLastPlayed(), a.getLastPlayed()));

                for (int i = 0; i < 5; i++) {
                    if (i < this.worlds.size()) {
                        slotButtons[i].setMessage(Component.literal(this.worlds.get(i).getLevelName()));
                    } else {
                        slotButtons[i].setMessage(Component.literal("- empty -"));
                    }
                }
                this.updateButtons();
            });
        }, this.minecraft);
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

        guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, 20, 0xFFFFFF);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }
}