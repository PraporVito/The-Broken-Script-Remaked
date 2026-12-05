package com.praporvito.thebrokenscriptremaked.event;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.world.MikhailProgress;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.Random;

/**
 * Дневная прогрессия Михаила:
 * phase 0 — обычный (раз в день шанс 50%), после его смерти → phase 1;
 * phase 1 — на следующий день появляется повреждённый;
 * phase 2 — через 3 дня после повреждённого появляется corrupted;
 * phase 3 — цепочка завершена.
 */
@EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID)
public class MikhailSpawnHandler {
    private static final Random RANDOM = new Random();

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel().isClientSide() || !(event.getLevel() instanceof ServerLevel level)) return;
        if (level != level.getServer().overworld()) return;
        if (level.getGameTime() % 400 != 0) return;

        long day = level.getDayTime() / 24000L;
        MikhailProgress progress = MikhailProgress.get(level);
        if (day <= progress.lastProcessedDay) return;
        progress.lastProcessedDay = day;

        Player player = level.getRandomPlayer();
        if (player == null) return;

        switch (progress.phase) {
            case 0 -> {
                if (!progress.normalSpawned && RANDOM.nextDouble() < 0.5D) {
                    if (spawn(level, player, TheBrokenScriptRemaked.MIKHAIL.get(), 30.0D, 45.0D, 2)) {
                        progress.normalSpawned = true;
                        progress.normalSpawnDay = day;
                    }
                }
            }
            case 1 -> {
                if (day >= progress.damagedSpawnDay) {
                    if (spawn(level, player, TheBrokenScriptRemaked.MIKHAIL_DAMAGED.get(), 45.0D, 65.0D, 4)) {
                        progress.phase = 2;
                        progress.damagedSpawnDay = day;
                    }
                }
            }
            case 2 -> {
                if (day >= progress.damagedSpawnDay + 3L) {
                    if (spawn(level, player, TheBrokenScriptRemaked.MIKHAIL_CORRUPTED.get(), 35.0D, 50.0D, 5)) {
                        progress.phase = 3;
                    }
                }
            }
            default -> {
            }
        }

        progress.setDirty();
    }

    private static boolean spawn(ServerLevel level, Player player, EntityType<? extends Mob> type,
                                 double minDist, double maxDist, int heightBlocks) {
        BlockPos pos = findSpawnPos(level, player, minDist, maxDist, heightBlocks);
        if (pos == null) return false;

        Mob entity = type.create(level);
        if (entity == null) return false;

        entity.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, RANDOM.nextFloat() * 360.0F, 0.0F);
        level.addFreshEntity(entity);
        return true;
    }

    private static BlockPos findSpawnPos(ServerLevel level, Player player, double minDist,
                                         double maxDist, int heightBlocks) {
        Vec3 eye = player.getEyePosition();

        for (int i = 0; i < 60; i++) {
            double angle = RANDOM.nextDouble() * Math.PI * 2.0;
            double distance = minDist + RANDOM.nextDouble() * (maxDist - minDist);
            int x = (int) (player.getX() + Math.cos(angle) * distance);
            int z = (int) (player.getZ() + Math.sin(angle) * distance);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos basePos = new BlockPos(x, y, z);
            if (!level.isLoaded(basePos)) continue;

            // Только на холме (не ниже игрока) — не за холмом и не в яме.
            if (y < player.getY()) continue;

            boolean clear = true;
            for (int h = 0; h < heightBlocks; h++) {
                if (!level.getBlockState(basePos.above(h)).isAir()) {
                    clear = false;
                    break;
                }
            }
            if (!clear) continue;

            // Проверка прямой видимости от глаз игрока до центра будущей сущности.
            Vec3 target = new Vec3(basePos.getX() + 0.5D,
                    basePos.getY() + heightBlocks * 0.5D,
                    basePos.getZ() + 0.5D);
            ClipContext clip = new ClipContext(eye, target,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player);
            if (level.clip(clip).getType() != HitResult.Type.MISS) continue;

            return basePos;
        }
        return null;
    }
}
