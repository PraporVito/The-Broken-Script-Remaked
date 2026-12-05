package com.praporvito.thebrokenscriptremaked.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class RetroChunkGenerator extends ChunkGenerator {

    public static final MapCodec<RetroChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    BiomeSource.CODEC.fieldOf("biome_source").forGetter(gen -> gen.biomeSource),
                    NoiseGeneratorSettings.CODEC.fieldOf("settings").forGetter(gen -> gen.settings)
            ).apply(instance, RetroChunkGenerator::new)
    );

    private final Holder<NoiseGeneratorSettings> settings;
    private RetroOctaveNoise baseHeightNoise;
    private RetroOctaveNoise hillNoise;
    private RetroOctaveNoise detail3DNoise;
    private RetroOctaveNoise tempNoise;
    private RetroOctaveNoise humidityNoise;

    public RetroChunkGenerator(BiomeSource biomeSource, Holder<NoiseGeneratorSettings> settings) {
        super(biomeSource);
        this.settings = settings;
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    private synchronized void initNoise(RandomState randomState) {
        if (baseHeightNoise == null || tempNoise == null) {
            RandomSource random = randomState.getOrCreateRandomFactory(
                    ResourceLocation.fromNamespaceAndPath("thebrokenscriptremaked", "retro_noise")
            ).fromHashOf("retro_alpha_1015");

            baseHeightNoise = new RetroOctaveNoise(random, 4);
            hillNoise = new RetroOctaveNoise(random, 3);
            detail3DNoise = new RetroOctaveNoise(random, 2);
            tempNoise = new RetroOctaveNoise(random, 2);
            humidityNoise = new RetroOctaveNoise(random, 2);
        }
    }

    private int computeAlphaHeight(int blockX, int blockZ) {
        // Низкочастотный шум континентов: 70% суши, 30% морей/океанов
        double continent = baseHeightNoise.getValue(blockX * 0.0028D, 0.0D, blockZ * 0.0028D);
        double hills = hillNoise.getValue(blockX * 0.013D, 10.0D, blockZ * 0.013D);

        // Извилистый речной шум с мягкими пологими берегами (ширина ~20-30 блоков)
        double riverRaw = Math.abs(tempNoise.getValue(blockX * 0.0025D, 80.0D, blockZ * 0.0025D));
        double riverCarve = 0.0D;
        if (riverRaw < 0.065D && continent > -0.1D) {
            // Плавная S-кривая (smoothstep), чтобы берега реки были пологими, а не обрывом
            double t = 1.0D - (riverRaw / 0.065D);
            double smooth = t * t * (3.0D - 2.0D * t);
            riverCarve = smooth * 8.5D;
        }

        // Базовая высота: при continent > -0.25 это суша (Y 65..82), при < -0.25 плавно уходит в море (Y 48..63)
        double baseElevation = (continent + 0.22D) * 11.0D;
        // На дне моря холмы сглаживаем, на суше оставляем мягкий рельеф Alpha
        double hillFactor = continent > -0.22D ? Math.max(0.0D, hills) * 6.0D : hills * 1.5D;

        int surfaceY = (int) Math.round(64.5D + baseElevation + hillFactor - riverCarve);
        return Math.max(45, Math.min(90, surfaceY));
    }

    @Override
    public CompletableFuture<ChunkAccess> createBiomes(RandomState randomState, Blender blender, StructureManager structureManager, ChunkAccess chunk) {
        initNoise(randomState);
        List<Holder<Biome>> possible = this.biomeSource.possibleBiomes().stream().toList();

        return CompletableFuture.supplyAsync(() -> {
            chunk.fillBiomesFromNoise((x, y, z, sampler) -> {
                int blockX = QuartPos.toBlock(x);
                int blockZ = QuartPos.toBlock(z);

                // Масштаб 0.0045 -> плавные органические биомы размером ~200-300 блоков
                double temp = tempNoise.getValue(blockX * 0.0045D, 0.0D, blockZ * 0.0045D);
                double humid = humidityNoise.getValue(blockX * 0.0045D, 50.0D, blockZ * 0.0045D);

                net.minecraft.resources.ResourceKey<Biome> targetKey;
                if (temp > 0.32D) {
                    targetKey = Biomes.DESERT;
                } else if (temp < -0.28D) {
                    targetKey = humid > 0.0D ? Biomes.TAIGA : Biomes.SNOWY_PLAINS;
                } else {
                    targetKey = humid > 0.05D ? Biomes.FOREST : Biomes.PLAINS;
                }

                for (Holder<Biome> holder : possible) {
                    if (holder.is(targetKey)) {
                        return holder;
                    }
                }
                return possible.get(0);
            }, randomState.sampler());
            return chunk;
        });
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState, StructureManager structureManager, ChunkAccess chunk) {
        initNoise(randomState);

        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockState water = Blocks.WATER.defaultBlockState();
        BlockState bedrock = Blocks.BEDROCK.defaultBlockState();

        int startX = chunk.getPos().getMinBlockX();
        int startZ = chunk.getPos().getMinBlockZ();
        int seaLevel = getSeaLevel();

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int blockX = startX + x;
                int blockZ = startZ + z;
                int surfaceY = computeAlphaHeight(blockX, blockZ);

                for (int y = 0; y < 128; y++) {
                    pos.set(x, y, z);

                    if (y == 0) {
                        chunk.setBlockState(pos, bedrock, false);
                    } else if (y <= surfaceY) {
                        if (y > surfaceY - 3 && y > seaLevel + 2) {
                            double detail = detail3DNoise.getValue(blockX * 0.04D, y * 0.06D, blockZ * 0.04D);
                            if (detail < -0.55D) {
                                continue;
                            }
                        }
                        chunk.setBlockState(pos, stone, false);
                    } else if (y <= seaLevel) {
                        chunk.setBlockState(pos, water, false);
                    }
                }
            }
        }

        RandomSource random = randomState.getOrCreateRandomFactory(
                ResourceLocation.fromNamespaceAndPath("thebrokenscriptremaked", "retro_features")
        ).fromHashOf(chunk.getPos().toString());

        generateDirtAndGravelBlobs(chunk, random);
        generateWormCaves(chunk, random.nextLong());

        return CompletableFuture.completedFuture(chunk);
    }
    private void generateDirtAndGravelBlobs(ChunkAccess chunk, RandomSource random) {
        int blobCount = 5 + random.nextInt(8);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int i = 0; i < blobCount; i++) {
            int x = random.nextInt(16);
            int y = 5 + random.nextInt(45);
            int z = random.nextInt(16);

            BlockState block = random.nextBoolean() ? Blocks.DIRT.defaultBlockState() : Blocks.GRAVEL.defaultBlockState();
            int size = 1 + random.nextInt(3);

            for (int dx = -size; dx <= size; dx++) {
                for (int dy = -size; dy <= size; dy++) {
                    for (int dz = -size; dz <= size; dz++) {
                        if (dx * dx + dy * dy + dz * dz < size * size + random.nextInt(3)) {
                            pos.set(x + dx, y + dy, z + dz);
                            if (pos.getY() < 1 || pos.getY() >= 128) continue;
                            if (chunk.getBlockState(pos).is(Blocks.STONE)) {
                                chunk.setBlockState(pos, block, false);
                            }
                        }
                    }
                }
            }
        }
    }

    private void generateWormCaves(ChunkAccess chunk, long seed) {
        ChunkPos currentPos = chunk.getPos();

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int originX = currentPos.x + dx;
                int originZ = currentPos.z + dz;

                long chunkSeed = (long) originX * 341873128712L + (long) originZ * 132897987541L;
                RandomSource chunkRandom = RandomSource.create(chunkSeed);

                int wormCount = 1 + chunkRandom.nextInt(2);
                for (int i = 0; i < wormCount; i++) {
                    double startX = (originX << 4) + chunkRandom.nextDouble() * 16.0;
                    double startY = 12.0 + chunkRandom.nextDouble() * 42.0;
                    double startZ = (originZ << 4) + chunkRandom.nextDouble() * 16.0;

                    carveWorm(chunk, chunkSeed + i, startX, startY, startZ);
                }
            }
        }
    }

    private void carveWorm(ChunkAccess chunk, long seed, double x, double y, double z) {
        RandomSource random = RandomSource.create(seed);
        RetroPerlinNoise noiseX = new RetroPerlinNoise(random);
        RetroPerlinNoise noiseY = new RetroPerlinNoise(random);
        RetroPerlinNoise noiseZ = new RetroPerlinNoise(random);

        double radius = 1.4 + random.nextDouble() * 1.3;
        int maxSteps = 280 + random.nextInt(180);

        double dirX = random.nextDouble() - 0.5;
        double dirY = (random.nextDouble() - 0.5) * 0.1;
        double dirZ = random.nextDouble() - 0.5;

        double len = Math.sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ);
        dirX /= len;
        dirY /= len;
        dirZ /= len;

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int step = 0; step < maxSteps; step++) {
            double speed = 0.1;
            dirX += noiseX.getValue(x * 0.05, y * 0.05, z * 0.05) * speed;
            dirY += noiseY.getValue(x * 0.05, y * 0.05, z * 0.05) * (speed * 0.2);
            dirZ += noiseZ.getValue(x * 0.05, y * 0.05, z * 0.05) * speed;

            if (y < 12) dirY = Math.abs(dirY) + 0.05;
            if (y > 54) dirY = -Math.abs(dirY) - 0.05;

            len = Math.sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ);
            if (len > 0) {
                dirX /= len;
                dirY /= len;
                dirZ /= len;
            }

            x += dirX;
            y += dirY;
            z += dirZ;

            radius += (random.nextDouble() - 0.5) * 0.1;
            radius = Math.max(0.8, Math.min(radius, 2.3));

            int cx = (int) x;
            int cy = (int) y;
            int cz = (int) z;
            int r = (int) Math.ceil(radius);

            for (int bx = cx - r; bx <= cx + r; bx++) {
                for (int by = cy - r; by <= cy + r; by++) {
                    for (int bz = cz - r; bz <= cz + r; bz++) {
                        pos.set(bx, by, bz);
                        if (!chunk.getPos().equals(new ChunkPos(pos))) continue;
                        if (by < 1 || by >= 127) continue;

                        double distSq = (bx - x) * (bx - x) + (by - y) * (by - y) + (bz - z) * (bz - z);
                        if (distSq <= radius * radius) {
                            if (chunk.getBlockState(pos).is(Blocks.STONE)) {
                                chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), false);
                            }
                        }
                    }
                }
            }

            if (y < 5 || y > 62) break;
        }
    }
    @Override
    public void buildSurface(WorldGenRegion region, StructureManager structures, RandomState randomState, ChunkAccess chunk) {
        initNoise(randomState);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int seaLevel = getSeaLevel();
        int maxY = getGenDepth();

        int startX = chunk.getPos().getMinBlockX();
        int startZ = chunk.getPos().getMinBlockZ();

        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                int worldX = startX + x;
                int worldZ = startZ + z;

                // Смещаем координаты шумом на ±6 блоков, чтобы убрать ступеньки 4x4 на границе биомов
                double jitterX = detail3DNoise.getValue(worldX * 0.12D, 0.0D, worldZ * 0.12D) * 6.0D;
                double jitterZ = detail3DNoise.getValue(worldX * 0.12D, 30.0D, worldZ * 0.12D) * 6.0D;

                int sampleX = (int) Math.round(worldX + jitterX);
                int sampleZ = (int) Math.round(worldZ + jitterZ);

                for (int y = maxY - 1; y >= 0; y--) {
                    pos.set(x, y, z);
                    BlockState state = chunk.getBlockState(pos);

                    if (state.is(Blocks.STONE)) {
                        BlockState above = chunk.getBlockState(pos.above());
                        if (above.isAir() || above.is(Blocks.WATER) || above.is(Blocks.CAVE_AIR)) {

                            Holder<Biome> biome = region.getBiome(new BlockPos(sampleX, y, sampleZ));

                            boolean isDesert = biome.is(Biomes.DESERT) || biome.is(Biomes.BEACH) || biome.is(Biomes.BADLANDS);
                            BlockState topBlock = isDesert ? Blocks.SAND.defaultBlockState() : Blocks.GRASS_BLOCK.defaultBlockState();
                            BlockState fillerBlock = isDesert ? Blocks.SAND.defaultBlockState() : Blocks.DIRT.defaultBlockState();

                            if (above.is(Blocks.WATER) || y < seaLevel) {
                                if (y >= seaLevel - 4) {
                                    // Мелководье и пляжи — песок
                                    topBlock = Blocks.SAND.defaultBlockState();
                                    fillerBlock = Blocks.SAND.defaultBlockState();
                                } else {
                                    // Глубокое дно океана — земля и гравий, как в Alpha
                                    topBlock = Blocks.DIRT.defaultBlockState();
                                    fillerBlock = Blocks.GRAVEL.defaultBlockState();
                                }
                            }

                            chunk.setBlockState(pos, topBlock, false);

                            boolean isCold = biome.is(Biomes.SNOWY_PLAINS) || biome.is(Biomes.TAIGA);
                            if (isCold) {
                                if (above.is(Blocks.WATER) && y == seaLevel - 1) {
                                    // Замораживаем верхний слой воды в лёд
                                    chunk.setBlockState(pos.above(), Blocks.ICE.defaultBlockState(), false);
                                } else if (above.isAir() && topBlock.is(Blocks.GRASS_BLOCK)) {
                                    // Кладём ровный снежный покров прямо на траву
                                    chunk.setBlockState(pos.above(), Blocks.SNOW.defaultBlockState(), false);
                                }
                            }

                            for (int i = 1; i <= 3; i++) {
                                BlockPos below = pos.below(i);
                                if (chunk.getBlockState(below).is(Blocks.STONE)) {
                                    chunk.setBlockState(below, fillerBlock, false);
                                }
                            }
                            break;
                        }
                    }
                }
            }
        }
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState randomState) {
        initNoise(randomState);
        int surface = computeAlphaHeight(x, z);
        if (type == Heightmap.Types.WORLD_SURFACE_WG || type == Heightmap.Types.WORLD_SURFACE) {
            return Math.max(surface, getSeaLevel()) + 1;
        }
        return surface + 1;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState randomState) {
        initNoise(randomState);
        int surface = computeAlphaHeight(x, z);
        int seaLevel = getSeaLevel();
        BlockState[] states = new BlockState[128];

        for (int y = 0; y < 128; y++) {
            if (y == 0) states[y] = Blocks.BEDROCK.defaultBlockState();
            else if (y <= surface) states[y] = Blocks.STONE.defaultBlockState();
            else if (y <= seaLevel) states[y] = Blocks.WATER.defaultBlockState();
            else states[y] = Blocks.AIR.defaultBlockState();
        }
        return new NoiseColumn(0, states);
    }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState randomState, BlockPos pos) {
        info.add("Retro Alpha 1.0.15 Generator");
    }

    @Override
    public void applyCarvers(WorldGenRegion region, long seed, RandomState randomState, BiomeManager biomeManager, StructureManager structures, ChunkAccess chunk, GenerationStep.Carving step) {}

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {
        ChunkPos chunkPos = region.getCenter();
        Holder<Biome> biome = region.getBiome(chunkPos.getWorldPosition().atY(region.getMaxBuildHeight() - 1));
        RandomSource random = RandomSource.create(region.getSeed() ^ (chunkPos.x * 341873128712L + chunkPos.z * 132897987541L));
        NaturalSpawner.spawnMobsForChunkGeneration(region, biome, chunkPos, random);
    }

    @Override
    public int getGenDepth() { return 128; }

    @Override
    public int getSeaLevel() { return 64; }

    @Override
    public int getMinY() { return 0; }

    @Override
    public void createStructures(RegistryAccess registryAccess, ChunkGeneratorStructureState structureState, StructureManager structureManager, ChunkAccess chunk, StructureTemplateManager structureTemplateManager) {}

    @Override
    public void createReferences(WorldGenLevel level, StructureManager structureManager, ChunkAccess chunk) {}
}
