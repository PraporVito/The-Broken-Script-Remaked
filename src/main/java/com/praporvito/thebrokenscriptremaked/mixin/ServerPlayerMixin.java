package com.praporvito.thebrokenscriptremaked.mixin;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.world.MazeTimerManager;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public class ServerPlayerMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void tbs$voidTeleport(CallbackInfo ci) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        // Если игрок упал ниже бедрока (-64)
        if (player.getY() < player.level().getMinBuildHeight() - 10) {
            ResourceKey<Level> mazeKey = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "labyrinth"));
            ServerLevel mazeLevel = player.getServer().getLevel(mazeKey);

            // Если мы еще не в лабиринте, телепортируем
            if (mazeLevel != null && player.level() != mazeLevel) {
                player.teleportTo(mazeLevel, 4.0, 2.0, 4.0, player.getYRot(), player.getXRot());
                MazeTimerManager.startTimer(player);
            }
        }
    }
}