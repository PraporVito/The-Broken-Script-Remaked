package com.praporvito.thebrokenscriptremaked.world;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

public class StructureSpawner {
    public static final String[] CORRUPTED_STRUCTURES = {
            "corrupted1", "corrupted2", "corruptedpart",
            "crosscorrupted", "homecorrupted1", "homecorrupted2"
    };

    public static boolean spawnRandomStructure(ServerLevel level, BlockPos playerPos) {
        RandomSource random = level.getRandom();
        String structureName = CORRUPTED_STRUCTURES[random.nextInt(CORRUPTED_STRUCTURES.length)];
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, structureName);
        StructureTemplateManager manager = level.getStructureManager();
        StructureTemplate template = manager.get(id).orElse(null);

        if (template == null) {
            System.err.println("[TBS] Не удалось загрузить структуру: " + id);
            return false;
        }

        Rotation rotation = Rotation.values()[random.nextInt(4)];
        Vec3i size = template.getSize();

        int width = (rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90) ? size.getZ() : size.getX();
        int length = (rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90) ? size.getX() : size.getZ();

        BlockPos spawnPos = findValidPlacement(level, playerPos, width, length);
        if (spawnPos == null) {
            System.err.println("[TBS] Не удалось найти ровную площадку для: " + structureName);
            return false;
        }

        // Выравниваем землю под структуру ПЕРЕД её установкой
        flattenTerrain(level, spawnPos, width, length);

        StructurePlaceSettings settings = new StructurePlaceSettings()
                .setRotation(rotation)
                .setMirror(Mirror.NONE)
                .setIgnoreEntities(true)
                .setLiquidSettings(LiquidSettings.APPLY_WATERLOGGING);

        // Ставим структуру
        boolean success = template.placeInWorld(level, spawnPos, spawnPos, settings, random, 3);

        if (success) {
            System.out.println("[TBS] " + structureName + " встроена на " + spawnPos);
        }
        return success;
    }

    private static BlockPos findValidPlacement(ServerLevel level, BlockPos playerPos, int width, int length) {
        RandomSource random = level.getRandom();

        for (int attempt = 0; attempt < 40; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double dist = 45.0 + random.nextDouble() * 55.0;

            int x = (int) (playerPos.getX() + Math.cos(angle) * dist);
            int z = (int) (playerPos.getZ() + Math.sin(angle) * dist);

            int minY = Integer.MAX_VALUE;
            int maxY = Integer.MIN_VALUE;
            boolean hasWater = false;

            // Сканируем каждый блок площади (плюс отступ 1 блок)
            for (int dx = -1; dx <= width + 1; dx++) {
                for (int dz = -1; dz <= length + 1; dz++) {
                    int checkX = x + dx;
                    int checkZ = z + dz;
                    int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, checkX, checkZ);

                    minY = Math.min(minY, y);
                    maxY = Math.max(maxY, y);

                    // Если под площадкой вода — отменяем спавн в этом месте
                    if (level.getBlockState(new BlockPos(checkX, y - 1, checkZ)).is(Blocks.WATER)) {
                        hasWater = true;
                        break;
                    }
                }
                if (hasWater) break;
            }

            // Если склон слишком крутой (больше 3 блоков перепада) или вода — ищем дальше
            if (maxY - minY > 3 || hasWater) continue;

            // Ставим структуру ровно на САМУЮ НИЗКУЮ точку, чтобы её не засыпало землей
            return new BlockPos(x, minY, z);
        }
        return null;
    }

    private static void flattenTerrain(ServerLevel level, BlockPos basePos, int width, int length) {
        int groundY = basePos.getY(); // Уровень, на котором будет стоять структура

        // Проходим по всей площади структуры
        for (int dx = 0; dx < width; dx++) {
            for (int dz = 0; dz < length; dz++) {
                BlockPos currentPos = basePos.offset(dx, 0, dz);

                // 1. Сносим всё, что ВЫШЕ уровня земли (деревья, траву, верхушки холмов)
                for (int y = 1; y <= 15; y++) {
                    BlockPos abovePos = currentPos.above(y);
                    if (!level.getBlockState(abovePos).isAir()) {
                        level.setBlock(abovePos, Blocks.AIR.defaultBlockState(), 2);
                    }
                }

                // 2. Засыпаем всё, что НИЖЕ уровня земли (ямы, овраги), чтобы не было пустоты
                for (int y = -1; y >= -5; y--) {
                    BlockPos belowPos = currentPos.offset(0, y, 0);
                    if (!level.getBlockState(belowPos).isSolid()) {
                        level.setBlock(belowPos, Blocks.DIRT.defaultBlockState(), 2);
                    }
                }
            }
        }
    }
}