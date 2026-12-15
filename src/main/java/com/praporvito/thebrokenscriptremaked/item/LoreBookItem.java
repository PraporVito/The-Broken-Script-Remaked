package com.praporvito.thebrokenscriptremaked.item;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.network.OpenLoreBookPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.StringUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * Read-only lore book. Opens the vanilla-style book screen with texture pages
 * from textures/books/ instead of editable text.
 */
public class LoreBookItem extends Item {
    public static final String NBT_TITLE = "Title";
    public static final String NBT_AUTHOR = "Author";
    public static final String NBT_PAGES = "Pages";

    public LoreBookItem(Properties properties) {
        super(properties);
    }

    public static ItemStack createBook(String title, String author, List<String> pages) {
        ItemStack stack = new ItemStack(TheBrokenScriptRemaked.LORE_BOOK.get());
        setContent(stack, new LoreBookContent(
                title == null ? "" : title,
                author == null ? "" : author,
                pages == null ? List.of() : pages));
        return stack;
    }

    /**
     * Writes book data both into the typed component and into custom NBT
     * (custom_data: Title, Author, Pages).
     */
    public static void setContent(ItemStack stack, LoreBookContent content) {
        stack.set(ModDataComponents.LORE_BOOK_CONTENT.get(), content);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putString(NBT_TITLE, content.title());
            tag.putString(NBT_AUTHOR, content.author());
            ListTag pageList = new ListTag();
            for (String page : content.pages()) {
                pageList.add(StringTag.valueOf(page));
            }
            tag.put(NBT_PAGES, pageList);
        });
    }

    public static LoreBookContent getContent(ItemStack stack) {
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData != null) {
            CompoundTag tag = customData.copyTag();
            if (tag.contains(NBT_PAGES, Tag.TAG_LIST)) {
                String title = tag.getString(NBT_TITLE);
                String author = tag.getString(NBT_AUTHOR);
                ListTag pageList = tag.getList(NBT_PAGES, Tag.TAG_STRING);
                List<String> pages = new ArrayList<>(pageList.size());
                for (int i = 0; i < pageList.size(); i++) {
                    pages.add(pageList.getString(i));
                }
                return new LoreBookContent(title, author, pages);
            }
        }
        LoreBookContent content = stack.get(ModDataComponents.LORE_BOOK_CONTENT.get());
        return content == null ? LoreBookContent.EMPTY : content;
    }

    @Override
    public Component getName(ItemStack stack) {
        String title = getContent(stack).title();
        if (!StringUtil.isBlank(title)) {
            return Component.literal(title);
        }
        return super.getName(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        LoreBookContent content = getContent(stack);
        if (!StringUtil.isBlank(content.author())) {
            tooltipComponents.add(Component.translatable("book.byAuthor", content.author()).withStyle(ChatFormatting.GRAY));
        }
        int pageCount = content.pages().isEmpty() ? 1 : content.pages().size();
        tooltipComponents.add(Component.translatable("tbs.lore_book.page_count", pageCount).withStyle(ChatFormatting.GRAY));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            LoreBookContent content = getContent(stack);
            List<String> pages = content.pages().isEmpty() ? List.of(LorePages.BASIC) : content.pages();
            PacketDistributor.sendToPlayer(serverPlayer,
                    new OpenLoreBookPayload(content.title(), content.author(), pages));
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
