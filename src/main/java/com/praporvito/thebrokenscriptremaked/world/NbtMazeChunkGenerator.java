package com.praporvito.thebrokenscriptremaked.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class NbtMazeChunkGenerator extends ChunkGenerator {

    public static final MapCodec<NbtMazeChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    BiomeSource.CODEC.fieldOf("biome_source").forGetter(gen -> gen.biomeSource),
                    NoiseGeneratorSettings.CODEC.fieldOf("settings").forGetter(gen -> gen.settings)
            ).apply(instance, NbtMazeChunkGenerator::new)
    );

    private final Holder<NoiseGeneratorSettings> settings;

    private static final ResourceLocation ROOM_STRUCTURE =
            ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "room");
    private static final ResourceLocation CORRIDOR_STRUCTURE =
            ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "corridor");
    private static final ResourceLocation EXIT_STRUCTURE =
            ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "exit");

    public NbtMazeChunkGenerator(BiomeSource biomeSource, Holder<NoiseGeneratorSettings> settings) {
        super(biomeSource);
        this.settings = settings;
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState, StructureManager structureManager, ChunkAccess chunk) {
        BlockState bedrock = Blocks.BEDROCK.defaultBlockState();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                chunk.setBlockState(pos.set(x, 0, z), bedrock, false);
                chunk.setBlockState(pos.set(x, 7, z), bedrock, false);
            }
        }
        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structureManager) {
        StructureTemplateManager manager = level.getLevel().getStructureManager();
        Optional<StructureTemplate> roomOpt = manager.get(ROOM_STRUCTURE);
        Optional<StructureTemplate> corrOpt = manager.get(CORRIDOR_STRUCTURE);
        if (roomOpt.isEmpty() || corrOpt.isEmpty()) return;

        // Автоматически читаем реальные размеры твоих NBT файлов!
        Vec3i roomSize = roomOpt.get().getSize();
        Vec3i corrSize = corrOpt.get().getSize();

        int rW = roomSize.getX(); // реальная ширина комнаты по X
        int cW = corrSize.getX(); // реальная ширина коридора по X
        int stepZ = corrSize.getZ(); // реальная длина секции по Z
        int stripWidth = rW + cW + rW; // полная ширина полосы: [комната] + [коридор] + [комната]

        long seed = level.getSeed();
        int chunkMinX = chunk.getPos().getMinBlockX();
        int chunkMinZ = chunk.getPos().getMinBlockZ();
        int chunkMaxX = chunkMinX + 15;
        int chunkMaxZ = chunkMinZ + 15;

        int minStrip = Math.floorDiv(chunkMinX, stripWidth);
        int maxStrip = Math.floorDiv(chunkMaxX, stripWidth);
        int minCellZ = Math.floorDiv(chunkMinZ, stepZ);
        int maxCellZ = Math.floorDiv(chunkMaxZ, stepZ);

        for (int strip = minStrip; strip <= maxStrip; strip++) {
            int baseX = strip * stripWidth;

            for (int cellZ = minCellZ; cellZ <= maxCellZ; cellZ++) {
                int baseZ = cellZ * stepZ;

                // 1. Левая комната (X = baseX .. baseX + rW - 1), развернута на 180° вправо в коридор
                if (isInsideChunk(baseX, chunkMinX, chunkMaxX) && isInsideChunk(baseZ, chunkMinZ, chunkMaxZ)) {
                    BlockPos leftPos = new BlockPos(baseX + rW - 1, 1, baseZ + roomSize.getZ() - 1);
                    placeTemplate(level, roomOpt.get(), leftPos, Rotation.CLOCKWISE_180, seed ^ strip ^ cellZ);
                }

                // 2. Центральный коридор (X = baseX + rW) — ровно 1 выход на каждые ~560 блоков по Z
                int corrX = baseX + rW;
                if (isInsideChunk(corrX, chunkMinX, chunkMaxX) && isInsideChunk(baseZ, chunkMinZ, chunkMaxZ)) {
                    int sectorZ = Math.floorDiv(baseZ, 560); // Сектор длиной 560 блоков
                    int cellsInSector = Math.max(1, 560 / stepZ); // 70 секций при stepZ = 8
                    long sectorHash = (strip * 73856093L) ^ (sectorZ * 19349663L) ^ seed;

                    // Выбираем ровно 1 целевую ячейку внутри сектора 560 блоков
                    int targetCellZ = (sectorZ * cellsInSector) + Math.floorMod((int) (sectorHash >> 8), cellsInSector);

                    // Исключаем первые 200 блоков от спавна (Z = -200..200), чтобы выход не выпал сразу под ногами
                    boolean farEnough = Math.abs(baseZ) >= 200;
                    boolean isExit = farEnough && (cellZ == targetCellZ);

                    long hash = (strip * 73856093L) ^ (cellZ * 19349663L) ^ seed;
                    StructureTemplate corrTemplate = isExit ? manager.get(EXIT_STRUCTURE).orElse(corrOpt.get()) : corrOpt.get();
                    placeTemplate(level, corrTemplate, new BlockPos(corrX, 1, baseZ), Rotation.NONE, hash);

                    if (isExit) {
                        BlockPos center = new BlockPos(corrX + cW / 2, 0, baseZ + stepZ / 2);
                        BlockPos[] cross = { center, center.north(), center.south(), center.east(), center.west() };
                        BlockState air = Blocks.AIR.defaultBlockState();
                        for (BlockPos p : cross) {
                            level.setBlock(p, air, 2);
                            level.setBlock(p.above(), air, 2);
                        }
                    }
                }

                // 3. Правая комната впритык после коридора (X = baseX + rW + cW), без поворота (вход влево в коридор)
                int rightX = baseX + rW + cW;
                if (isInsideChunk(rightX, chunkMinX, chunkMaxX) && isInsideChunk(baseZ, chunkMinZ, chunkMaxZ)) {
                    BlockPos rightPos = new BlockPos(rightX, 1, baseZ);
                    placeTemplate(level, roomOpt.get(), rightPos, Rotation.NONE, seed ^ strip ^ cellZ ^ 1L);
                }
            }
        }
    }

    private boolean isInsideChunk(int coord, int min, int max) {
        return coord >= min && coord <= max;
    }

    private void placeTemplate(WorldGenLevel level, StructureTemplate template, BlockPos pos, Rotation rotation, long seed) {
        StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(rotation);
        template.placeInWorld(level, pos, pos, settings, RandomSource.create(seed), 2);
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState randomState) {
        return 2;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState randomState) {
        BlockState[] states = new BlockState[level.getHeight()];
        for (int y = 0; y < level.getHeight(); y++) {
            states[y] = (y == 0 || y == 7) ? Blocks.BEDROCK.defaultBlockState() : Blocks.AIR.defaultBlockState();
        }
        return new NoiseColumn(0, states);
    }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState randomState, BlockPos pos) {
        info.add("Infinite NBT Room Maze (Auto-Fit)");
    }

    @Override
    public void buildSurface(WorldGenRegion region, StructureManager structures, RandomState randomState, ChunkAccess chunk) {}

    @Override
    public void applyCarvers(WorldGenRegion region, long seed, RandomState randomState, BiomeManager biomeManager, StructureManager structures, ChunkAccess chunk, GenerationStep.Carving step) {}

    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {}

    @Override
    public int getGenDepth() { return 32; }

    @Override
    public int getSeaLevel() { return 0; }

    @Override
    public int getMinY() { return 0; }

    @Override
    public void createStructures(RegistryAccess registryAccess, ChunkGeneratorStructureState structureState, StructureManager structureManager, ChunkAccess chunk, StructureTemplateManager structureTemplateManager) {}

    @Override
    public void createReferences(WorldGenLevel level, StructureManager structureManager, ChunkAccess chunk) {}
}
