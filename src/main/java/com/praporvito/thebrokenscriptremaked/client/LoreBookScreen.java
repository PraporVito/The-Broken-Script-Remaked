package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.item.LorePages;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Vanilla BookViewScreen layout, but page content is a texture from textures/books/.
 * The book is read-only: there is no writing/editing screen.
 */
public class LoreBookScreen extends Screen {
    private static final ResourceLocation BOOK_LOCATION =
            ResourceLocation.withDefaultNamespace("textures/gui/book.png");
    private static final int IMAGE_WIDTH = 192;
    private static final int IMAGE_HEIGHT = 192;
    private static final int PAGE_CONTROLS_Y = 176;

    private final List<String> pages;
    private int currentPage;
    private PageButton forwardButton;
    private PageButton backButton;

    public LoreBookScreen(String title, String author, List<String> pages) {
        super(Component.literal(title == null ? "" : title));
        this.pages = pages == null || pages.isEmpty() ? List.of(LorePages.BASIC) : List.copyOf(pages);
    }

    @Override
    protected void init() {
        this.createMenuControls();
        this.createPageControlButtons();
    }

    protected void createMenuControls() {
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
                .bounds(this.width / 2 - 100, 196, 200, 20)
                .build());
    }

    protected void createPageControlButtons() {
        int x = (this.width - IMAGE_WIDTH) / 2;
        this.forwardButton = this.addRenderableWidget(new PageButton(
                x + 116, PAGE_CONTROLS_Y, true, button -> this.pageForward(), true));
        this.backButton = this.addRenderableWidget(new PageButton(
                x + 43, PAGE_CONTROLS_Y, false, button -> this.pageBack(), true));
        this.updateButtonVisibility();
    }

    protected void pageBack() {
        if (this.currentPage > 0) {
            this.currentPage--;
        }
        this.updateButtonVisibility();
    }

    protected void pageForward() {
        if (this.currentPage < this.pages.size() - 1) {
            this.currentPage++;
        }
        this.updateButtonVisibility();
    }

    private void updateButtonVisibility() {
        this.forwardButton.visible = this.currentPage < this.pages.size() - 1;
        this.backButton.visible = this.currentPage > 0;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (super.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        switch (keyCode) {
            case 266:
                this.backButton.onPress();
                return true;
            case 267:
                this.forwardButton.onPress();
                return true;
            default:
                return false;
        }
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderTransparentBackground(guiGraphics);
        int x = (this.width - IMAGE_WIDTH) / 2;
        int y = 2;
        guiGraphics.blit(BOOK_LOCATION, x, y, 0, 0, IMAGE_WIDTH, IMAGE_HEIGHT);

        ResourceLocation pageTexture = this.getPageTexture(this.currentPage);
        guiGraphics.blit(pageTexture, x, y, 0.0F, 0.0F, 256, 256, 256, 256);
    }

    private ResourceLocation getPageTexture(int pageIndex) {
        String page = this.pages.get(Math.max(0, Math.min(pageIndex, this.pages.size() - 1)));
        String normalized = LorePages.normalize(page);
        if (!LorePages.isValidName(normalized)) {
            normalized = LorePages.BASIC;
        }
        ResourceLocation location = ResourceLocation.fromNamespaceAndPath(
                TheBrokenScriptRemaked.MODID, "textures/books/" + normalized + ".png");
        if (this.minecraft != null && this.minecraft.getResourceManager().getResource(location).isEmpty()) {
            location = ResourceLocation.fromNamespaceAndPath(
                    TheBrokenScriptRemaked.MODID, "textures/books/" + LorePages.BASIC + ".png");
        }
        return location;
    }
}
