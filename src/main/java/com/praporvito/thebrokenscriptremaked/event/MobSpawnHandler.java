package com.praporvito.thebrokenscriptremaked.event;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.Monster;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

@EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID)
public class MobSpawnHandler {
    @SubscribeEvent
    public static void onMobSpawn(FinalizeSpawnEvent event) {
        if (event.getEntity() instanceof Monster) {
            ServerLevel level = event.getLevel().getLevel();

            // Проверяем, ночь ли сейчас
            if (level.isNight()) {
                // С шансом 80% отменяем спавн враждебного моба
                if (level.random.nextFloat() < 0.8F) {
                    event.setSpawnCancelled(true);
                }
            }
        }
    }
}