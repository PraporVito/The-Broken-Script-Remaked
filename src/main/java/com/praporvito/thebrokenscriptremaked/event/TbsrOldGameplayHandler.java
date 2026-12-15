package com.praporvito.thebrokenscriptremaked.event;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.util.ILivingEntityMixin;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID)
public class TbsrOldGameplayHandler {

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide) {
            // Отключаем голод и ванильную регенерацию
            player.getFoodData().setFoodLevel(20);
            player.getFoodData().setSaturation(0.0F);
            player.getFoodData().setExhaustion(0.0F);

            // Отключаем кулдаун ударов (механика до 1.9)
            if (player instanceof ILivingEntityMixin duck) {
                duck.tbsr$setAttackStrengthTicker(100);
            }
        }
    }

    @SubscribeEvent
    public static void onStartUse(LivingEntityUseItemEvent.Start event) {
        if (event.getItem().has(DataComponents.FOOD)) {
            event.setDuration(1);
        }
    }

    @SubscribeEvent
    public static void onEatFood(LivingEntityUseItemEvent.Finish event) {
        ItemStack stack = event.getItem();
        if (event.getEntity() instanceof Player player) {
            FoodProperties food = stack.get(DataComponents.FOOD);
            if (food != null && food.nutrition() > 0) {
                player.heal(food.nutrition() * 2.0F);
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 1.0F, 1.0F);
            }
        }
    }

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (event.getEntity() instanceof Player player) {
            if (!player.hasEffect(MobEffects.REGENERATION) && event.getAmount() <= 1.0F) {
                event.setAmount(0);
            }
        }
    }

    @SubscribeEvent
    public static void onMobSpawn(FinalizeSpawnEvent event) {
        if (event.getEntity() instanceof Monster) {
            ServerLevel level = event.getLevel().getLevel();
            if (level.isNight() && level.random.nextFloat() < 0.8F) {
                event.setSpawnCancelled(true);
            }
        }
    }

    /**
     * Alpha 1.0.15: удар ЛКМ по овце снимает с неё 1 белую шерсть и делает её остриженной.
     */
    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) {
            return;
        }
        if (event.getTarget() instanceof Sheep sheep && !sheep.isSheared() && !sheep.isBaby()) {
            sheep.setSheared(true);
            sheep.spawnAtLocation(new ItemStack(Items.WHITE_WOOL, 1));
            sheep.level().playSound(null, sheep, SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1.0F, 1.0F);
            sheep.gameEvent(GameEvent.SHEAR, player);
        }
    }

    /**
     * Alpha 1.0.15: дропы мобов отличались от современных (перья у зомби, только стрелы у скелета и т.д.).
     */
    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        EntityType<?> type = event.getEntity().getType();
        Item alphaDrop = null;
        boolean cookedOnFire = false;

        if (type == EntityType.SHEEP) {
            // В Alpha овца при смерти не дропает ничего (шерсть снимается ударом).
            event.getDrops().clear();
            return;
        } else if (type == EntityType.ZOMBIE) {
            alphaDrop = Items.FEATHER;
        } else if (type == EntityType.SKELETON) {
            alphaDrop = Items.ARROW;
        } else if (type == EntityType.SPIDER) {
            alphaDrop = Items.STRING;
        } else if (type == EntityType.CHICKEN) {
            alphaDrop = Items.FEATHER;
        } else if (type == EntityType.COW) {
            alphaDrop = Items.LEATHER;
        } else if (type == EntityType.PIG) {
            alphaDrop = Items.PORKCHOP;
            cookedOnFire = true;
        } else {
            return;
        }

        event.getDrops().clear();
        int count = event.getEntity().getRandom().nextInt(3);
        if (count > 0) {
            Item item = cookedOnFire && event.getEntity().isOnFire() ? Items.COOKED_PORKCHOP : alphaDrop;
            event.getDrops().add(new ItemEntity(
                    event.getEntity().level(),
                    event.getEntity().getX(),
                    event.getEntity().getY(),
                    event.getEntity().getZ(),
                    new ItemStack(item, count)));
        }
    }

    /**
     * До Beta 1.7 TNT поджигался ударом ЛКМ (в том числе рукой).
     */
    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        Player player = event.getEntity();
        Level level = player.level();
        BlockPos pos = event.getPos();
        if (player.isSpectator() || !level.getBlockState(pos).is(Blocks.TNT)) {
            return;
        }

        event.setCanceled(true);
        event.setUseBlock(TriState.FALSE);
        event.setUseItem(TriState.FALSE);

        if (level instanceof ServerLevel) {
            level.removeBlock(pos, false);
            PrimedTnt tnt = new PrimedTnt(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player);
            level.addFreshEntity(tnt);
            level.playSound(null, tnt.getX(), tnt.getY(), tnt.getZ(),
                    SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.gameEvent(player, GameEvent.PRIME_FUSE, pos);
        }
    }
}
