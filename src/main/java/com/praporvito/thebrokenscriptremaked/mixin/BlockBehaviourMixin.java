package com.praporvito.thebrokenscriptremaked.mixin;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Set;

@Mixin(BlockBehaviour.class)
public abstract class BlockBehaviourMixin {

    @Unique
    private static Set<Block> alphaOresCache = null;

    @Inject(method = "getDrops", at = @At("RETURN"), cancellable = true)
    private void dropOreBlockInsteadOfRaw(BlockState state, LootParams.Builder params, CallbackInfoReturnable<List<ItemStack>> cir) {
        if (alphaOresCache == null) {
            alphaOresCache = Set.of(
                    Blocks.IRON_ORE,
                    Blocks.DEEPSLATE_IRON_ORE,
                    Blocks.GOLD_ORE,
                    Blocks.DEEPSLATE_GOLD_ORE,
                    Blocks.COPPER_ORE,
                    Blocks.DEEPSLATE_COPPER_ORE
            );
        }

        Block block = state.getBlock();
        if (alphaOresCache.contains(block) && !cir.getReturnValue().isEmpty()) {
            cir.setReturnValue(List.of(new ItemStack(block.asItem())));
        }
    }
}
