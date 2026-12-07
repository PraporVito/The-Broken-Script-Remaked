package com.praporvito.thebrokenscriptremaked.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.Mth;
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

    private RetroOctaveNoise minLimitPerlinNoise;
    private RetroOctaveNoise maxLimitPerlinNoise;
    private RetroOctaveNoise mainPerlinNoise;
    private RetroOctaveNoise beachNoise;
    private RetroOctaveNoise surfaceDepthNoise;
    private RetroOctaveNoise scaleNoise;
    private RetroOctaveNoise depthNoise;

    public RetroChunkGenerator(BiomeSource biomeSource, Holder<NoiseGeneratorSettings> settings) {
        super(biomeSource);
        this.settings = settings;
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    private synchronized void initNoise(RandomState randomState) {
        if (minLimitPerlinNoise == null) {
            RandomSource random = randomState.getOrCreateRandomFactory(
                    ResourceLocation.fromNamespaceAndPath("thebrokenscriptremaked", "retro_alpha_1015")
            ).fromHashOf("alpha_terrain_seed");

            this.minLimitPerlinNoise = new RetroOctaveNoise(random, 16);
            this.maxLimitPerlinNoise = new RetroOctaveNoise(random, 16);
            this.mainPerlinNoise = new RetroOctaveNoise(random, 8);
            this.beachNoise = new RetroOctaveNoise(random, 4);
            this.surfaceDepthNoise = new RetroOctaveNoise(random, 4);
            this.scaleNoise = new RetroOctaveNoise(random, 10);
            this.depthNoise = new RetroOctaveNoise(random, 16);
        }
    }

    private double[] generateDensityMap(int chunkX, int chunkZ) {
        int sizeX = 5;
        int sizeY = 17;
        int sizeZ = 5;
        double[] densityMap = new double[sizeX * sizeY * sizeZ];

        int startGridX = chunkX * 4;
        int startGridZ = chunkZ * 4;

        int index = 0;
        for (int x = 0; x < sizeX; x++) {
            int gx = startGridX + x;
            for (int z = 0; z < sizeZ; z++) {
                int gz = startGridZ + z;

                // Плавный континентальный рельеф и холмистость (масштаб 0.025 на сетку = ~160 блоков)
                double depthVal = this.depthNoise.getValue(gx * 0.025D, 10.0D, gz * 0.025D);
                double scaleVal = (this.scaleNoise.getValue(gx * 0.04D, 0.0D, gz * 0.04D) + 1.5D) * 0.5D;
                scaleVal = Mth.clamp(scaleVal, 0.25D, 1.5D);

                // Базовая высота поверхности в ячейках сетки (8.0 = Y=64, уровень моря)
                // Сдвиг +0.4D гарантирует, что ~75% мира — суша, а ~25% — озёра и моря
                double baseHeight = 8.2D + depthVal * 2.2D;

                for (int y = 0; y < sizeY; y++) {
                    // Вертикальный градиент: ниже baseHeight плотность положительная (камень), выше — отрицательная (воздух)
                    double densityOffset = ((y - baseHeight) * 6.0D) / scaleVal;
                    if (densityOffset < 0.0D) {
                        densityOffset *= 2.5D;
                    }

                    // 3D-шум для скал, арок и нависающих обрывов
                    double nx = gx * 0.08D;
                    double ny = y * 0.16D;
                    double nz = gz * 0.08D;

                    double minVal = this.minLimitPerlinNoise.getValue(nx, ny, nz) * 14.0D;
                    double maxVal = this.maxLimitPerlinNoise.getValue(nx, ny, nz) * 14.0D;
                    double selector = (this.mainPerlinNoise.getValue(nx * 0.25D, ny * 0.25D, nz * 0.25D) * 1.5D) + 0.5D;

                    double terrainNoise;
                    if (selector < 0.0D) {
                        terrainNoise = minVal;
                    } else if (selector > 1.0D) {
                        terrainNoise = maxVal;
                    } else {
                        terrainNoise = minVal + (maxVal - minVal) * selector;
                    }

                    terrainNoise -= densityOffset;

                    // Плавное затухание у верхней границы мира (Y > 104)
                    if (y > sizeY - 4) {
                        double topFade = (y - (sizeY - 4)) / 3.0D;
                        terrainNoise = terrainNoise * (1.0D - topFade) + (-10.0D * topFade);
                    }

                    densityMap[index++] = terrainNoise;
                }
            }
        }
        return densityMap;
    }
    @Override
    public CompletableFuture<ChunkAccess> createBiomes(RandomState randomState, Blender blender, StructureManager structureManager, ChunkAccess chunk) {
        List<Holder<Biome>> possible = this.biomeSource.possibleBiomes().stream().toList();
        Holder<Biome> alphaBiome = possible.stream()
                .filter(b -> b.is(Biomes.PLAINS))
                .findFirst()
                .orElse(possible.get(0));

        return CompletableFuture.supplyAsync(() -> {
            chunk.fillBiomesFromNoise((x, y, z, sampler) -> alphaBiome, randomState.sampler());
            return chunk;
        });
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState, StructureManager structureManager, ChunkAccess chunk) {
        initNoise(randomState);

        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockState water = Blocks.WATER.defaultBlockState();
        BlockState bedrock = Blocks.BEDROCK.defaultBlockState();

        int seaLevel = getSeaLevel();
        double[] densityMap = generateDensityMap(chunk.getPos().x, chunk.getPos().z);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int cellX = 0; cellX < 4; cellX++) {
            for (int cellZ = 0; cellZ < 4; cellZ++) {
                for (int cellY = 0; cellY < 16; cellY++) {
                    double d000 = densityMap[((cellX * 5 + cellZ) * 17) + cellY];
                    double d001 = densityMap[((cellX * 5 + (cellZ + 1)) * 17) + cellY];
                    double d100 = densityMap[(((cellX + 1) * 5 + cellZ) * 17) + cellY];
                    double d101 = densityMap[(((cellX + 1) * 5 + (cellZ + 1)) * 17) + cellY];

                    double d010 = densityMap[((cellX * 5 + cellZ) * 17) + (cellY + 1)];
                    double d011 = densityMap[((cellX * 5 + (cellZ + 1)) * 17) + (cellY + 1)];
                    double d110 = densityMap[(((cellX + 1) * 5 + cellZ) * 17) + (cellY + 1)];
                    double d111 = densityMap[(((cellX + 1) * 5 + (cellZ + 1)) * 17) + (cellY + 1)];

                    for (int subY = 0; subY < 8; subY++) {
                        double ty = subY / 8.0D;
                        double d00 = Mth.lerp(ty, d000, d010);
                        double d01 = Mth.lerp(ty, d001, d011);
                        double d10 = Mth.lerp(ty, d100, d110);
                        double d11 = Mth.lerp(ty, d101, d111);

                        int y = cellY * 8 + subY;

                        for (int subX = 0; subX < 4; subX++) {
                            double tx = subX / 4.0D;
                            double d0 = Mth.lerp(tx, d00, d10);
                            double d1 = Mth.lerp(tx, d01, d11);

                            int x = cellX * 4 + subX;

                            for (int subZ = 0; subZ < 4; subZ++) {
                                double tz = subZ / 4.0D;
                                double density = Mth.lerp(tz, d0, d1);

                                int z = cellZ * 4 + subZ;
                                pos.set(x, y, z);

                                if (y == 0) {
                                    chunk.setBlockState(pos, bedrock, false);
                                } else if (density > 0.0D) {
                                    chunk.setBlockState(pos, stone, false);
                                } else if (y < seaLevel) {
                                    chunk.setBlockState(pos, water, false);
                                }
                            }
                        }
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
        int blobCount = 8 + random.nextInt(10);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int i = 0; i < blobCount; i++) {
            int x = random.nextInt(16);
            int y = 5 + random.nextInt(50); // Строго под землёй (ниже Y=55), не трогаем поверхность
            int z = random.nextInt(16);

            BlockState block = random.nextBoolean() ? Blocks.DIRT.defaultBlockState() : Blocks.GRAVEL.defaultBlockState();
            int size = 2 + random.nextInt(3);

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

                if (chunkRandom.nextInt(3) != 0) continue;

                int wormCount = 1 + chunkRandom.nextInt(3);
                for (int i = 0; i < wormCount; i++) {
                    double startX = (originX << 4) + chunkRandom.nextDouble() * 16.0;
                    double startY = 8.0 + chunkRandom.nextDouble() * 75.0;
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

        double radius = 1.6 + random.nextDouble() * 2.2;
        int maxSteps = 220 + random.nextInt(160);

        double dirX = random.nextDouble() - 0.5;
        double dirY = (random.nextDouble() - 0.5) * 0.35;
        double dirZ = random.nextDouble() - 0.5;

        double len = Math.sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ);
        dirX /= len;
        dirY /= len;
        dirZ /= len;

        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        for (int step = 0; step < maxSteps; step++) {
            double speed = 0.14;
            dirX += noiseX.getValue(x * 0.05, y * 0.05, z * 0.05) * speed;
            dirY += noiseY.getValue(x * 0.05, y * 0.05, z * 0.05) * (speed * 0.45);
            dirZ += noiseZ.getValue(x * 0.05, y * 0.05, z * 0.05) * speed;

            if (y < 10) dirY = Math.abs(dirY) + 0.08;

            len = Math.sqrt(dirX * dirX + dirY * dirY + dirZ * dirZ);
            if (len > 0) {
                dirX /= len;
                dirY /= len;
                dirZ /= len;
            }

            x += dirX;
            y += dirY;
            z += dirZ;

            radius += (random.nextDouble() - 0.5) * 0.18;
            radius = Math.max(1.1, Math.min(radius, 3.6));

            int cx = (int) x;
            int cy = (int) y;
            int cz = (int) z;
            int r = (int) Math.ceil(radius);

            for (int bx = cx - r; bx <= cx + r; bx++) {
                for (int by = cy - r; by <= cy + r; by++) {
                    for (int bz = cz - r; bz <= cz + r; bz++) {
                        pos.set(bx, by, bz);
                        if (!chunk.getPos().equals(new ChunkPos(pos))) continue;
                        if (by < 1 || by >= 126) continue;

                        double distSq = (bx - x) * (bx - x) + (by - y) * (by - y) + (bz - z) * (bz - z);
                        if (distSq <= radius * radius) {
                            BlockState current = chunk.getBlockState(pos);
                            if (current.is(Blocks.STONE) && !chunk.getBlockState(pos.above()).is(Blocks.WATER)) {
                                chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), false);
                            }
                        }
                    }
                }
            }

            if (y < 4 || y > 115) break;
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

                double beachVal = this.beachNoise.getValue(worldX * 0.03125D, 0.0D, worldZ * 0.03125D);
                double gravelVal = this.beachNoise.getValue(worldX * 0.03125D, 100.0D, worldZ * 0.03125D);

                boolean isSandBeach = beachVal > -0.1D;
                boolean isGravelBeach = gravelVal > 0.45D;

                // Если шум уходит в минус — на крутых пиках проступает голый камень (вайб Alpha)
                double depthNoiseVal = this.surfaceDepthNoise.getValue(worldX * 0.05D, 0.0D, worldZ * 0.05D);
                int soilDepth = depthNoiseVal < -0.65D ? 0 : Math.max(2, (int) (depthNoiseVal + 3.0D));

                int remainingDepth = -1;
                BlockState topBlock = Blocks.GRASS_BLOCK.defaultBlockState();
                BlockState fillerBlock = Blocks.DIRT.defaultBlockState();

                for (int y = maxY - 1; y >= 0; y--) {
                    pos.set(x, y, z);
                    BlockState state = chunk.getBlockState(pos);

                    if (state.isAir() || state.is(Blocks.WATER)) {
                        remainingDepth = -1;
                        continue;
                    }

                    if (state.is(Blocks.STONE)) {
                        if (remainingDepth == -1) {
                            if (soilDepth == 0 && y > seaLevel + 16) {
                                // Голый камень на скалистых участках
                                topBlock = Blocks.STONE.defaultBlockState();
                                fillerBlock = Blocks.STONE.defaultBlockState();
                            } else if (y >= seaLevel - 3 && y <= seaLevel) {
                                // Пляжи строго на уровне воды (Y = 60..63), не лезут на луга
                                if (isGravelBeach && y < seaLevel) {
                                    topBlock = Blocks.GRAVEL.defaultBlockState();
                                    fillerBlock = Blocks.GRAVEL.defaultBlockState();
                                } else if (isSandBeach) {
                                    topBlock = Blocks.SAND.defaultBlockState();
                                    fillerBlock = Blocks.SAND.defaultBlockState();
                                } else {
                                    topBlock = Blocks.GRASS_BLOCK.defaultBlockState();
                                    fillerBlock = Blocks.DIRT.defaultBlockState();
                                }
                            } else if (y < seaLevel - 3) {
                                topBlock = Blocks.DIRT.defaultBlockState();
                                fillerBlock = Blocks.GRAVEL.defaultBlockState();
                            } else {
                                topBlock = Blocks.GRASS_BLOCK.defaultBlockState();
                                fillerBlock = Blocks.DIRT.defaultBlockState();
                            }

                            if (y < seaLevel && topBlock.is(Blocks.GRASS_BLOCK)) {
                                topBlock = Blocks.DIRT.defaultBlockState();
                            }

                            chunk.setBlockState(pos, topBlock, false);
                            remainingDepth = soilDepth;
                        } else if (remainingDepth > 0) {
                            remainingDepth--;
                            chunk.setBlockState(pos, fillerBlock, false);
                        }
                    }
                }
            }
        }
    }
    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState randomState) {
        return getSeaLevel() + 1;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState randomState) {
        BlockState[] states = new BlockState[128];
        for (int y = 0; y < 128; y++) {
            states[y] = y == 0 ? Blocks.BEDROCK.defaultBlockState() : Blocks.AIR.defaultBlockState();
        }
        return new NoiseColumn(0, states);
    }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState randomState, BlockPos pos) {
        info.add("Retro Alpha 1.0.15 3D Generator");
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
    public int getSeaLevel() { return 63; }

    @Override
    public int getMinY() { return 0; }

    @Override
    public void createStructures(RegistryAccess registryAccess, ChunkGeneratorStructureState structureState, StructureManager structureManager, ChunkAccess chunk, StructureTemplateManager structureTemplateManager) {}

    @Override
    public void createReferences(WorldGenLevel level, StructureManager structureManager, ChunkAccess chunk) {}
}
