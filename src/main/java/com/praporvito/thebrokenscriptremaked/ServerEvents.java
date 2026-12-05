package com.praporvito.thebrokenscriptremaked;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID)
public class ServerEvents {

    @SubscribeEvent
    public static void onPlayerJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;

        MinecraftServer server = sp.getServer();
        if (server == null) return;

        // ИСПОЛЬЗУЕМ isBanned, так как contains - protected
        if (server.getPlayerList().getBans().isBanned(sp.getGameProfile())) {
            sp.connection.disconnect(Component.literal(
                    "§4You have been permanently banned by §cIntegrity§4.\n" +
                            "§7You will become one of us."));
        }
    }
}