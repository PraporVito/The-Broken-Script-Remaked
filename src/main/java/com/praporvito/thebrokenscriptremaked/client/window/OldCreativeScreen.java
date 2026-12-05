package com.praporvito.thebrokenscriptremaked.client.window;

import com.praporvito.thebrokenscriptremaked.AlphaContentFilter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

public class OldCreativeScreen extends Screen {
    private static final int COLS = 9;
    private static final int VISIBLE_ROWS = 8;
    private static final int SLOT_SIZE = 18;

    private final List<ItemStack> allItems = new ArrayList<>();
    private int scrollRow = 0;

    private int guiLeft;
    private int guiTop;
    private final int guiWidth = 195;
    private final int guiHeight = 208;

    public OldCreativeScreen() {
        super(Component.literal("Item Selection"));
    }

    @Override
    protected void init() {
        super.init();
        this.guiLeft = (this.width - this.guiWidth) / 2;
        this.guiTop = (this.height - this.guiHeight) / 2;

        if (this.allItems.isEmpty()) {
            for (Item item : BuiltInRegistries.ITEM) {
                if (item == Items.AIR) continue;
                ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
                if (AlphaContentFilter.ALPHA_IDS.contains(id)) {
                    this.allItems.add(new ItemStack(item));
                }
            }
        }
    }

    private int getMaxScrollRows() {
        int totalRows = Mth.ceil((float) this.allItems.size() / COLS);
        return Math.max(0, totalRows - VISIBLE_ROWS);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int max = getMaxScrollRows();
        if (max > 0) {
            this.scrollRow = Mth.clamp(this.scrollRow - (int) Math.signum(scrollY), 0, max);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int startX = this.guiLeft + 9;
        int startY = this.guiTop + 18;

        // Клик по сетке предметов
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                int index = (this.scrollRow + row) * COLS + col;
                if (index >= this.allItems.size()) break;

                int x = startX + col * SLOT_SIZE;
                int y = startY + row * SLOT_SIZE;

                if (mouseX >= x && mouseX < x + SLOT_SIZE && mouseY >= y && mouseY < y + SLOT_SIZE) {
                    ItemStack clicked = this.allItems.get(index).copy();
                    if (button == 0) {
                        clicked.setCount(1);
                    } else if (button == 1 || button == 2) {
                        clicked.setCount(clicked.getMaxStackSize());
                    }
                    giveToPlayer(clicked);
                    return true;
                }
            }
        }

        // Клик по хотбару внизу окна
        var player = Minecraft.getInstance().player;
        if (player != null) {
            int hotbarY = this.guiTop + 184;
            for (int col = 0; col < 9; col++) {
                int x = startX + col * SLOT_SIZE;
                if (mouseX >= x && mouseX < x + SLOT_SIZE && mouseY >= hotbarY && mouseY < hotbarY + SLOT_SIZE) {
                    if (button == 1) {
                        // ПКМ по слоту хотбара очищает его
                        player.getInventory().setItem(col, ItemStack.EMPTY);
                        if (Minecraft.getInstance().gameMode != null) {
                            Minecraft.getInstance().gameMode.handleCreativeModeItemAdd(ItemStack.EMPTY, 36 + col);
                        }
                        return true;
                    }
                }
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void giveToPlayer(ItemStack stack) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.gameMode == null) return;

        var inv = mc.player.getInventory();
        // Ищем свободный слот в хотбаре (0..8) или стакаем с существующим
        for (int i = 0; i < 9; i++) {
            ItemStack existing = inv.getItem(i);
            if (!existing.isEmpty() && ItemStack.isSameItemSameComponents(existing, stack) && existing.getCount() < existing.getMaxStackSize()) {
                int add = Math.min(stack.getCount(), existing.getMaxStackSize() - existing.getCount());
                existing.grow(add);
                mc.gameMode.handleCreativeModeItemAdd(existing.copy(), 36 + i);
                return;
            }
        }
        for (int i = 0; i < 9; i++) {
            if (inv.getItem(i).isEmpty()) {
                inv.setItem(i, stack.copy());
                mc.gameMode.handleCreativeModeItemAdd(stack.copy(), 36 + i);
                return;
            }
        }
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        guiGraphics.fill(0, 0, this.width, this.height, 0x99101010);

        // Классическая серая рамка окна в стиле Beta 1.8
        guiGraphics.fill(this.guiLeft, this.guiTop, this.guiLeft + this.guiWidth, this.guiTop + this.guiHeight, 0xFFC6C6C6);
        // Светлые и тёмные фаски рамки
        guiGraphics.fill(this.guiLeft, this.guiTop, this.guiLeft + this.guiWidth - 1, this.guiTop + 2, 0xFFFFFFFF);
        guiGraphics.fill(this.guiLeft, this.guiTop, this.guiLeft + 2, this.guiTop + this.guiHeight - 1, 0xFFFFFFFF);
        guiGraphics.fill(this.guiLeft + 1, this.guiTop + this.guiHeight - 2, this.guiLeft + this.guiWidth, this.guiTop + this.guiHeight, 0xFF555555);
        guiGraphics.fill(this.guiLeft + this.guiWidth - 2, this.guiTop + 1, this.guiLeft + this.guiWidth, this.guiTop + this.guiHeight, 0xFF555555);

        guiGraphics.drawString(this.font, this.title, this.guiLeft + 8, this.guiTop + 6, 0x404040, false);

        int startX = this.guiLeft + 9;
        int startY = this.guiTop + 18;
        ItemStack hovered = ItemStack.EMPTY;

        // Сетка 9x8
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                int x = startX + col * SLOT_SIZE;
                int y = startY + row * SLOT_SIZE;
                drawSlot(guiGraphics, x, y);

                int index = (this.scrollRow + row) * COLS + col;
                if (index < this.allItems.size()) {
                    ItemStack stack = this.allItems.get(index);
                    guiGraphics.renderItem(stack, x + 1, y + 1);
                    if (mouseX >= x && mouseX < x + SLOT_SIZE && mouseY >= y && mouseY < y + SLOT_SIZE) {
                        guiGraphics.fill(x + 1, y + 1, x + 17, y + 17, 0x80FFFFFF);
                        hovered = stack;
                    }
                }
            }
        }

        // Полоса прокрутки справа
        int trackX = this.guiLeft + 175;
        int trackY = this.guiTop + 18;
        int trackH = VISIBLE_ROWS * SLOT_SIZE;
        guiGraphics.fill(trackX, trackY, trackX + 12, trackY + trackH, 0xFF8B8B8B);
        int maxScroll = getMaxScrollRows();
        int thumbY = maxScroll > 0 ? trackY + (int) ((trackH - 15) * ((float) this.scrollRow / maxScroll)) : trackY;
        guiGraphics.fill(trackX + 1, thumbY, trackX + 11, thumbY + 15, 0xFFC6C6C6);

        // Разделитель и хотбар игрока внизу
        var player = Minecraft.getInstance().player;
        if (player != null) {
            int hotbarY = this.guiTop + 184;
            for (int col = 0; col < 9; col++) {
                int x = startX + col * SLOT_SIZE;
                drawSlot(guiGraphics, x, hotbarY);
                ItemStack stack = player.getInventory().getItem(col);
                if (!stack.isEmpty()) {
                    guiGraphics.renderItem(stack, x + 1, hotbarY + 1);
                    guiGraphics.renderItemDecorations(this.font, stack, x + 1, hotbarY + 1);
                    if (mouseX >= x && mouseX < x + SLOT_SIZE && mouseY >= hotbarY && mouseY < hotbarY + SLOT_SIZE) {
                        guiGraphics.fill(x + 1, hotbarY + 1, x + 17, hotbarY + 17, 0x80FFFFFF);
                        hovered = stack;
                    }
                }
            }
        }

        super.render(guiGraphics, mouseX, mouseY, partialTick);

        if (!hovered.isEmpty()) {
            guiGraphics.renderTooltip(this.font, hovered, mouseX, mouseY);
        }
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Отключаем ванильный блюр 1.21.1
    }

    private static void drawSlot(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 17, y + 1, 0xFF373737);
        g.fill(x, y, x + 1, y + 17, 0xFF373737);
        g.fill(x + 1, y + 17, x + 18, y + 18, 0xFFFFFFFF);
        g.fill(x + 17, y + 1, x + 18, y + 18, 0xFFFFFFFF);
        g.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
