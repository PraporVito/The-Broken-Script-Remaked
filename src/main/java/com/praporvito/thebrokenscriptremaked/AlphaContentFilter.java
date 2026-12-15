package com.praporvito.thebrokenscriptremaked;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

@EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID)
public class AlphaContentFilter {

    public static final Set<ResourceLocation> ALPHA_IDS = new HashSet<>();

    public static final Set<ResourceLocation> ALLOWED_MOBS = Set.of(
            ResourceLocation.parse("minecraft:pig"),
            ResourceLocation.parse("minecraft:sheep"),
            ResourceLocation.parse("minecraft:cow"),
            ResourceLocation.parse("minecraft:chicken"),
            ResourceLocation.parse("minecraft:zombie"),
            ResourceLocation.parse("minecraft:skeleton"),
            ResourceLocation.parse("minecraft:spider"),
            ResourceLocation.parse("minecraft:creeper"),
            ResourceLocation.parse("minecraft:slime")
    );

    static {
        // --- БЛОКИ ---
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:air"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:stone"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:grass_block"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:dirt"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:cobblestone"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:oak_planks"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:oak_sapling"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:bedrock"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:water"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:lava"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:sand"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:gravel"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:gold_ore"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:iron_ore"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:coal_ore"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:oak_log"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:oak_leaves"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:sponge"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:glass"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:white_wool"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:dandelion"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:poppy"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:brown_mushroom"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:red_mushroom"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:gold_block"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:iron_block"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:stone_slab"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:bricks"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:tnt"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:bookshelf"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:mossy_cobblestone"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:obsidian"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:torch"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:fire"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:chest"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:diamond_ore"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:diamond_block"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:crafting_table"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:wheat"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:farmland"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:furnace"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:oak_sign"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:oak_door"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:ladder"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:rail"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:spawner"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:oak_stairs"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:cobblestone_stairs"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:redstone_wire"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:oak_wall_sign"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:lever"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:stone_pressure_plate"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:iron_door"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:oak_pressure_plate"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:redstone_ore"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:redstone_torch"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:redstone_wall_torch"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:stone_button"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:snow"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:ice"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:snow_block"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:cactus"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:clay"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:sugar_cane"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:jukebox"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:oak_fence"));

        // --- ПРЕДМЕТЫ (ИНСТРУМЕНТЫ, БРОНЯ, ЕДА И РЕСУРСЫ) ---
        // Дерево
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:wooden_sword"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:wooden_pickaxe"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:wooden_axe"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:wooden_shovel"));
        // Камень
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:stone_sword"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:stone_pickaxe"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:stone_axe"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:stone_shovel"));
        // Железо
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:iron_sword"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:iron_pickaxe"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:iron_axe"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:iron_shovel"));
        // Золото
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:golden_sword"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:golden_pickaxe"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:golden_axe"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:golden_shovel"));
        // Алмаз
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:diamond_sword"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:diamond_pickaxe"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:diamond_axe"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:diamond_shovel"));
        // Броня
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:leather_helmet"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:leather_chestplate"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:leather_leggings"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:leather_boots"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:iron_helmet"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:iron_chestplate"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:iron_leggings"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:iron_boots"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:golden_helmet"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:golden_chestplate"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:golden_leggings"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:golden_boots"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:diamond_helmet"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:diamond_chestplate"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:diamond_leggings"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:diamond_boots"));
        // Еда и прочее
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:apple"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:golden_apple"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:bread"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:porkchop"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:cooked_porkchop"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:mushroom_stew"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:cake"));
        // Ресурсы
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:coal"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:stick"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:iron_ingot"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:gold_ingot"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:diamond"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:redstone"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:clay_ball"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:brick"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:flint"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:string"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:feather"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:gunpowder"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:slime_ball"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:bone"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:sugar"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:paper"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:book"));
        // Разное
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:bucket"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:water_bucket"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:lava_bucket"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:milk_bucket"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:minecart"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:chest_minecart"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:furnace_minecart"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:saddle"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:oak_boat"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:bow"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:arrow"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:compass"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:clock"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:fishing_rod"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:painting"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:egg"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:snowball"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:music_disc_13"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:music_disc_cat"));
        ALPHA_IDS.add(ResourceLocation.parse("minecraft:flint_and_steel"));
    }

    public static boolean isAllowedInAlpha(ResourceLocation id) {
        return ALPHA_IDS.contains(id) || id.getNamespace().equals(TheBrokenScriptRemaked.MODID);
    }

    public static boolean isAllowedMob(EntityType<?> type) {
        ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        if (id == null) {
            return true;
        }
        return id.getNamespace().equals(TheBrokenScriptRemaked.MODID) || ALLOWED_MOBS.contains(id);
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof Mob && !isAllowedMob(entity.getType())) {
            entity.discard();
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        if (!isAllowedMob(event.getEntity().getType())) {
            event.setSpawnCancelled(true);
        }
    }

    @SubscribeEvent
    public static void filterCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        var toRemove = new ArrayList<ItemStack>();
        for (var entry : event.getParentEntries()) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(entry.getItem());
            if (!ALPHA_IDS.contains(id)) {
                toRemove.add(entry);
            }
        }
        for (var stack : toRemove) {
            event.remove(stack, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        }
    }

    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(event.getPlacedBlock().getBlock());
        if (!isAllowedInAlpha(id)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onItemPickup(ItemEntityPickupEvent.Pre event) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(event.getItemEntity().getItem().getItem());
        if (!isAllowedInAlpha(id)) {
            event.getItemEntity().discard();
            event.setCanPickup(TriState.FALSE);
        }
    }
    @SubscribeEvent
    public static void onPlayerTick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event) {
        var player = event.getEntity();
        if (player.level().isClientSide()) return;

        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty()) {
                ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
                if (!isAllowedInAlpha(id)) {
                    inv.setItem(i, ItemStack.EMPTY);
                }
            }
        }
    }

    // === ВОТ СЮДА ВСТАВЛЯТЬ (вместо старого onScreenOpen перед последней '}' файла) ===
    @EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID, value = net.neoforged.api.distmarker.Dist.CLIENT)
    public static class ClientFilter {
        @SubscribeEvent
        public static void onScreenOpen(net.neoforged.neoforge.client.event.ScreenEvent.Opening event) {
            if (event.getNewScreen() instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen) {
                event.setNewScreen(new com.praporvito.thebrokenscriptremaked.client.window.OldCreativeScreen());
            }
        }
    }
}
