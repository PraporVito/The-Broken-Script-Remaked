package com.praporvito.thebrokenscriptremaked.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Set;

@Mixin(BlockBehaviour.class)
public abstract class TbsrBlockMixin {

    @Unique
    private static Set<Block> tbsr$alphaOresCache = null;

    @Inject(method = "getDestroyProgress", at = @At("HEAD"), cancellable = true)
    private void tbsr$makeBedrockBreakable(BlockState state, Player player, BlockGetter level, BlockPos pos, CallbackInfoReturnable<Float> cir) {
        if (state.is(Blocks.BEDROCK)) {
            float playerSpeed = player.getDestroySpeed(state);
            cir.setReturnValue(playerSpeed / 50.0F / 30.0F);
        }
    }

    @Inject(method = "getDrops", at = @At("RETURN"), cancellable = true)
    private void tbsr$dropOreBlockInsteadOfRaw(BlockState state, LootParams.Builder params, CallbackInfoReturnable<List<ItemStack>> cir) {
        if (tbsr$alphaOresCache == null) {
            tbsr$alphaOresCache = Set.of(
                    Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE,
                    Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE,
                    Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE
            );
        }

        Block block = state.getBlock();
        if (tbsr$alphaOresCache.contains(block) && !cir.getReturnValue().isEmpty()) {
            cir.setReturnValue(List.of(new ItemStack(block.asItem())));
        }
    }

    @Inject(method = "spawnAfterBreak", at = @At("HEAD"), cancellable = true)
    private void tbsr$removeXP(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropExperience, CallbackInfo ci) {
        if ((Object) this instanceof DropExperienceBlock) {
            ci.cancel();
        }
    }
}
