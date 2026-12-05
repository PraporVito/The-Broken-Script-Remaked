package com.praporvito.thebrokenscriptremaked.event;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID)
public class OldFoodHandler {

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide) {
            player.getFoodData().setFoodLevel(20);
            player.getFoodData().setSaturation(0.0F); // Отключаем ванильную регенерацию
            player.getFoodData().setExhaustion(0.0F);
        }
    }

    // МОМЕНТАЛЬНОЕ ПОЕДАНИЕ (1 тик)
    @SubscribeEvent
    public static void onStartUse(LivingEntityUseItemEvent.Start event) {
        if (event.getItem().has(DataComponents.FOOD)) {
            event.setDuration(1);
        }
    }

    // ВОССТАНОВЛЕНИЕ ХП ОТ ЕДЫ
    @SubscribeEvent
    public static void onEatFood(LivingEntityUseItemEvent.Finish event) {
        ItemStack stack = event.getItem();
        if (event.getEntity() instanceof Player player) {
            FoodProperties food = stack.get(DataComponents.FOOD);
            if (food != null && food.nutrition() > 0) {
                // 1 единица еды = 1 сердце (2 HP)
                player.heal(food.nutrition() * 2.0F);
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 1.0F, 1.0F);
            }
        }
    }

    // Блокируем ванильную регенерацию (но оставляем зелья)
    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        if (event.getEntity() instanceof Player player) {
            if (!player.hasEffect(MobEffects.REGENERATION) && event.getAmount() <= 1.0F) {
                event.setAmount(0);
            }
        }
    }
}