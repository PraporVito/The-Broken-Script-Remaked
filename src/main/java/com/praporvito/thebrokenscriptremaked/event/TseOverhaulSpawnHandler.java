package com.praporvito.thebrokenscriptremaked.event;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.entity.TseOverhaulEntity;
import com.praporvito.thebrokenscriptremaked.world.MoonPhaseManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.Random;

@EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID)
public class TseOverhaulSpawnHandler {
    private static final Random RANDOM = new Random();
    private static long nextSpawnDay = -1;

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel().isClientSide() || !(event.getLevel() instanceof ServerLevel level)) return;
        if (level.getGameTime() % 400 != 0) return;

        long currentDay = level.getDayTime() / 24000L;

        // Спавн после 7-й фазы луны
        if (!MoonPhaseManager.isCorrupted(currentDay)) return;
        if (MoonPhaseManager.getCustomMoonPhase(currentDay) < 7) return;

        if (nextSpawnDay == -1) {
            nextSpawnDay = currentDay + 5 + RANDOM.nextInt(5);
            return;
        }

        if (currentDay >= nextSpawnDay) {
            Player player = level.getRandomPlayer();
            if (player != null) {
                BlockPos spawnPos = findSpawnPos(level, player);
                if (spawnPos != null) {
                    TseOverhaulEntity entity = TheBrokenScriptRemaked.TSE_OVERHAUL.get().create(level);
                    if (entity != null) {
                        entity.moveTo(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D, 0, 0);
                        level.addFreshEntity(entity);
                        nextSpawnDay = currentDay + 5 + RANDOM.nextInt(5);
                    }
                }
            }
        }
    }

    private static BlockPos findSpawnPos(ServerLevel level, Player player) {
        for (int i = 0; i < 30; i++) {
            double angle = RANDOM.nextDouble() * Math.PI * 2.0;
            // Было 150-200, стало 100-125 (внутри tracking range 128)
            double distance = 100.0 + RANDOM.nextDouble() * 25.0;
            int x = (int) (player.getX() + Math.cos(angle) * distance);
            int z = (int) (player.getZ() + Math.sin(angle) * distance);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos basePos = new BlockPos(x, y, z);
            if (!level.isLoaded(basePos)) continue;
            if (level.getBlockState(basePos).isAir()
                    && level.getBlockState(basePos.above()).isAir()
                    && level.getBlockState(basePos.above(2)).isAir()) {
                return basePos;
            }
        }
        return null;
    }
}