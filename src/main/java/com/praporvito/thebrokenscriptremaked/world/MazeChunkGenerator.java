package com.praporvito.thebrokenscriptremaked.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.praporvito.thebrokenscriptremaked.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.levelgen.synth.PerlinSimplexNoise;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class MazeChunkGenerator extends ChunkGenerator {

    public static final MapCodec<MazeChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    BiomeSource.CODEC.fieldOf("biome_source").forGetter(gen -> gen.biomeSource),
                    NoiseGeneratorSettings.CODEC.fieldOf("settings").forGetter(gen -> gen.settings)
            ).apply(instance, MazeChunkGenerator::new)
    );

    private final Holder<NoiseGeneratorSettings> settings;
    private PerlinSimplexNoise corruptionNoise;
    private PerlinSimplexNoise detailNoise;
    private long cachedSeed = Long.MIN_VALUE;

    public MazeChunkGenerator(BiomeSource biomeSource, Holder<NoiseGeneratorSettings> settings) {
        super(biomeSource);
        this.settings = settings;
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    private void initNoise(long seed) {
        if (this.corruptionNoise == null || this.cachedSeed != seed) {
            this.cachedSeed = seed;
            this.corruptionNoise = new PerlinSimplexNoise(new LegacyRandomSource(seed ^ 0x5DEECE66DL), List.of(0));
            this.detailNoise = new PerlinSimplexNoise(new LegacyRandomSource(seed ^ 0xB5297A4DL), List.of(0));
        }
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState, StructureManager structureManager, ChunkAccess chunk) {
        long worldSeed = randomState.getOrCreateRandomFactory(ResourceLocation.fromNamespaceAndPath("thebrokenscriptremaked", "maze_seed"))
                .fromHashOf("maze_seed").nextLong();

        initNoise(worldSeed);

        int startX = chunk.getPos().getMinBlockX();
        int startZ = chunk.getPos().getMinBlockZ();

        BlockState bedrock = Blocks.BEDROCK.defaultBlockState();
        BlockState cobble = Blocks.COBBLESTONE.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState smoothStone = Blocks.SMOOTH_STONE.defaultBlockState();
        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockState corruption = ModBlocks.CORRUPTION.get().defaultBlockState();
        BlockState corruptedCmd = ModBlocks.CORRUPTED_COMMAND_BLOCK.get().defaultBlockState();

        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int worldX = startX + x;
                int worldZ = startZ + z;

                int cx = Math.floorDiv(worldX + 4, 8);
                int cz = Math.floorDiv(worldZ + 4, 8);
                int lx = Math.floorMod(worldX + 4, 8);
                int lz = Math.floorMod(worldZ + 4, 8);

                boolean solid = false;

                if (lx == 0) {
                    if (!hasPassageX(cx, cz, worldSeed)) {
                        solid = true;
                    } else if (lz < 2 || lz > 6) {
                        solid = true;
                    }
                }

                if (lz == 0) {
                    if (!hasPassageZ(cx, cz, worldSeed)) {
                        solid = true;
                    } else if (lx < 2 || lx > 6) {
                        solid = true;
                    }
                }

                // Редкие плавные очаги порчи размером 5-8 чанков (один очаг на ~350-450 блоков)
                double macroVal = corruptionNoise.getValue(worldX * 0.0045, worldZ * 0.0045, false);
                double edgeDetail = detailNoise.getValue(worldX * 0.07, worldZ * 0.07, false) * 0.12;
                boolean isCorruptedZone = (macroVal + edgeDetail) > 0.52;

                // Делим мир на регионы 4x5 чанков (64x80 блоков = 20 чанков)
                int regX = Math.floorDiv(worldX, 64);
                int regZ = Math.floorDiv(worldZ, 80);
                long regHash = (regX * 73856093L) ^ (regZ * 19349663L) ^ worldSeed;

                // Выбираем ровно одну комнату (8x8) внутри этого региона 64x80 (8 комнат по X, 10 по Z)
                int targetRoomX = (regX * 8) + Math.floorMod((int)(regHash >> 8), 8);
                int targetRoomZ = (regZ * 10) + Math.floorMod((int)(regHash >> 16), 10);

                // Пьедестал ставится строго в центре выбранной комнаты (lx == 4 && lz == 4)
                boolean hasPedestal = (cx == targetRoomX && cz == targetRoomZ && lx == 4 && lz == 4 && !solid);

                if (lx == 4 && lz == 4 && !solid) {
                    long roomHash = (cx * 918273645L) ^ (cz * 192837465L) ^ worldSeed;
                    // Шанс ~1.5% на комнату (в зараженной зоне шанс в 3 раза выше)
                    int chance = isCorruptedZone ? 45 : 15;
                    if (Math.abs(roomHash % 1000) < chance) {
                        hasPedestal = true;
                    }
                }

                for (int y = 0; y < 16; y++) {
                    BlockPos pos = new BlockPos(x, y, z);

                    if (y == 0 || y == 8) {
                        chunk.setBlockState(pos, bedrock, false);
                    } else if (y == 1) {
                        // Пол: в зоне порчи заменяется на CORRUPTION
                        chunk.setBlockState(pos, isCorruptedZone ? corruption : smoothStone, false);
                    } else if (y == 7) {
                        // Потолок: в зоне порчи заменяется на CORRUPTION
                        chunk.setBlockState(pos, isCorruptedZone ? corruption : stone, false);
                    } else if (y >= 2 && y <= 6) {
                        if (solid) {
                            // Стены: в зоне порчи заменяются на CORRUPTION (воздух не трогаем)
                            chunk.setBlockState(pos, isCorruptedZone ? corruption : cobble, false);
                        } else if (hasPedestal) {
                            // Пьедестал в центре комнаты: 2 блока порчи (Y=2,3) и командный блок сверху (Y=4)
                            if (y == 2 || y == 3) {
                                chunk.setBlockState(pos, corruption, false);
                            } else if (y == 4) {
                                chunk.setBlockState(pos, corruptedCmd, false);
                            } else {
                                chunk.setBlockState(pos, air, false);
                            }
                        } else {
                            chunk.setBlockState(pos, air, false);
                        }
                    } else {
                        chunk.setBlockState(pos, air, false);
                    }
                }
            }
        }

        return CompletableFuture.completedFuture(chunk);
    }

    private boolean hasPassageX(int cx, int cz, long seed) {
        long hash = (cx * 73856093L) ^ (cz * 19349663L) ^ seed;
        return Math.abs(hash % 100) < 50;
    }

    private boolean hasPassageZ(int cx, int cz, long seed) {
        long hash = (cx * 19349663L) ^ (cz * 73856093L) ^ (seed + 1);
        return Math.abs(hash % 100) < 50;
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState randomState) {
        return 1;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState randomState) {
        BlockState[] states = new BlockState[level.getHeight()];
        for (int y = 0; y < level.getHeight(); y++) {
            if (y == 0 || y == 8) {
                states[y] = Blocks.BEDROCK.defaultBlockState();
            } else if (y == 1) {
                states[y] = Blocks.SMOOTH_STONE.defaultBlockState();
            } else if (y == 7) {
                states[y] = Blocks.STONE.defaultBlockState();
            } else if (y >= 2 && y <= 6) {
                states[y] = Blocks.COBBLESTONE.defaultBlockState();
            } else {
                states[y] = Blocks.AIR.defaultBlockState();
            }
        }
        return new NoiseColumn(0, states);
    }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState randomState, BlockPos pos) {
        info.add("Infinite Maze Generator");
    }

    @Override
    public void buildSurface(WorldGenRegion region, StructureManager structures, RandomState randomState, ChunkAccess chunk) {}

    @Override
    public void applyCarvers(WorldGenRegion region, long seed, RandomState randomState, BiomeManager biomeManager, StructureManager structures, ChunkAccess chunk, GenerationStep.Carving step) {}

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {}

    @Override
    public int getGenDepth() { return 16; }

    @Override
    public int getSeaLevel() { return 0; }

    @Override
    public int getMinY() { return 0; }

    @Override
    public void createStructures(RegistryAccess registryAccess, ChunkGeneratorStructureState structureState, StructureManager structureManager, ChunkAccess chunk, StructureTemplateManager structureTemplateManager) {}

    @Override
    public void createReferences(WorldGenLevel level, StructureManager structureManager, ChunkAccess chunk) {}
}