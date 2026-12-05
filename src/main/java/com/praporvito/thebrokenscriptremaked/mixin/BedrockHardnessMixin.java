package com.praporvito.thebrokenscriptremaked.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.class)
public class BedrockHardnessMixin {

    @Inject(method = "getDestroyProgress", at = @At("HEAD"), cancellable = true)
    private void tbs$makeBedrockBreakable(BlockState state, Player player, BlockGetter level, BlockPos pos, CallbackInfoReturnable<Float> cir) {
        // Проверяем, что ломают именно бедрок
        if (state.is(Blocks.BEDROCK)) {
            // Стандартная формула Minecraft: скорость_игрока / твердость_блока / 30
            // Твердость обсидиана = 50.0F
            float playerSpeed = player.getDestroySpeed(state);
            float obsidianHardness = 50.0F;
            float progress = playerSpeed / obsidianHardness / 30.0F;
            cir.setReturnValue(progress);
        }
    }
}