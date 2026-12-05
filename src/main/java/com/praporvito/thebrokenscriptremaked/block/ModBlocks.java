package com.praporvito.thebrokenscriptremaked.block;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(TheBrokenScriptRemaked.MODID);

    public static final DeferredBlock<Block> CORRUPTION = BLOCKS.register("corruption",
            () -> new CorruptionBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.GLASS)
                    .lightLevel(state -> 3)
                    .randomTicks()
            ));

    // Новый блок corrupted_command_block
    public static final DeferredBlock<Block> CORRUPTED_COMMAND_BLOCK = BLOCKS.register("corrupted_command_block",
            () -> new CorruptedCommandBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> 5)
            ));
}
