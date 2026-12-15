package com.praporvito.thebrokenscriptremaked.item;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * A single lore page item. Using it adds this page to the first lore book
 * found in the player's inventory.
 */
public class LorePageItem extends Item {
    public static final String NBT_PAGE = "Page";

    public LorePageItem(Properties properties) {
        super(properties);
    }

    public static ItemStack createPage(String page) {
        String normalized = LorePages.normalize(page);
        if (!LorePages.isValidName(normalized)) {
            normalized = LorePages.BASIC;
        }
        ItemStack stack = new ItemStack(TheBrokenScriptRemaked.LORE_PAGE.get());
        setPage(stack, normalized);
        return stack;
    }

    /**
     * Writes page data both into the typed component and into custom NBT
     * (custom_data: Page).
     */
    public static void setPage(ItemStack stack, String page) {
        String normalized = LorePages.normalize(page);
        if (!LorePages.isValidName(normalized)) {
            normalized = LorePages.BASIC;
        }
        final String pageName = normalized;
        stack.set(ModDataComponents.LORE_PAGE_CONTENT.get(), new LorePageContent(pageName));
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(NBT_PAGE, pageName));
    }

    public static String getPage(ItemStack stack) {
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData != null) {
            CompoundTag tag = customData.copyTag();
            if (tag.contains(NBT_PAGE, Tag.TAG_STRING)) {
                String page = LorePages.normalize(tag.getString(NBT_PAGE));
                if (LorePages.isValidName(page)) {
                    return page;
                }
            }
        }
        LorePageContent content = stack.get(ModDataComponents.LORE_PAGE_CONTENT.get());
        return content == null ? LorePages.BASIC : content.page();
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.translatable("tbs.lore_page.page", getPage(stack)).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack pageStack = player.getItemInHand(hand);
        int bookSlot = findLoreBookSlot(player);

        if (level.isClientSide) {
            return bookSlot >= 0
                    ? InteractionResultHolder.sidedSuccess(pageStack, true)
                    : InteractionResultHolder.fail(pageStack);
        }

        if (bookSlot < 0) {
            player.displayClientMessage(Component.translatable("tbs.lore_page.no_book"), true);
            return InteractionResultHolder.fail(pageStack);
        }

        ItemStack bookStack = player.getInventory().getItem(bookSlot);
        LoreBookContent content = LoreBookItem.getContent(bookStack);
        List<String> pages = new ArrayList<>(content.pages());
        String page = getPage(pageStack);
        pages.add(page);

        ItemStack updatedBook = bookStack.copy();
        LoreBookItem.setContent(updatedBook, new LoreBookContent(content.title(), content.author(), pages));
        player.getInventory().setItem(bookSlot, updatedBook);
        player.getInventory().setChanged();

        if (!player.getAbilities().instabuild) {
            pageStack.shrink(1);
        }

        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.containerMenu.broadcastChanges();
        }

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.0F);
        player.displayClientMessage(
                Component.translatable("tbs.lore_page.added", pages.size()), true);

        return InteractionResultHolder.sidedSuccess(pageStack, false);
    }

    private static int findLoreBookSlot(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(TheBrokenScriptRemaked.LORE_BOOK.get())) {
                return i;
            }
        }
        return -1;
    }
}
