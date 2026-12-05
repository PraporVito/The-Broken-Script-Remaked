package com.praporvito.thebrokenscriptremaked.event;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.mixin.LivingEntityAccessor;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID)
public class OldHandler {
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide) {
            // Кулдаун атаки отключен
            ((LivingEntityAccessor) player).setAttackStrengthTicker(100);
        }
    }
}