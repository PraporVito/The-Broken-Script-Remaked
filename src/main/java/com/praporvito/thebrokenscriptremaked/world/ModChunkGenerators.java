package com.praporvito.thebrokenscriptremaked.world;

import com.mojang.serialization.MapCodec;
import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class ModChunkGenerators {
    public static final DeferredRegister<MapCodec<? extends ChunkGenerator>> CHUNK_GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, TheBrokenScriptRemaked.MODID);

    public static final Supplier<MapCodec<? extends ChunkGenerator>> RETRO_GENERATOR =
            CHUNK_GENERATORS.register("retro_11", () -> RetroChunkGenerator.CODEC);

    public static final Supplier<MapCodec<? extends ChunkGenerator>> MAZE_GENERATOR =
            CHUNK_GENERATORS.register("maze", () -> MazeChunkGenerator.CODEC);

    public static final Supplier<MapCodec<? extends ChunkGenerator>> NBT_MAZE =
            CHUNK_GENERATORS.register("nbt_maze", () -> NbtMazeChunkGenerator.CODEC);

    public static void register(IEventBus eventBus) {
        CHUNK_GENERATORS.register(eventBus);
    }
}
