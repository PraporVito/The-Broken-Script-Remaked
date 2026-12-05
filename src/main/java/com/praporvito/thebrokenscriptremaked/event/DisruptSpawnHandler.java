package com.praporvito.thebrokenscriptremaked.event;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.entity.DisruptEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.Random;

@EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID)
public class DisruptSpawnHandler {

    private static final Random RANDOM = new Random();
    private static long nextSpawnDay = -1;

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel().isClientSide() || !(event.getLevel() instanceof ServerLevel level)) return;
        if (level.dimension() != Level.OVERWORLD) return;

        // Проверяем раз в секунду (20 тиков)
        if (level.getGameTime() % 20 != 0) return;

        long currentDay = level.getDayTime() / 24000L;

        // Спавн только после 3-й фазы луны (день >= 3)
        if (currentDay < 3) return;

        // Спавн только ночью (время между 13000 и 23000)
        long dayTime = level.getDayTime() % 24000L;
        if (dayTime < 13000L || dayTime > 23000L) return;

        // Инициализация первого спавна
        if (nextSpawnDay == -1) {
            nextSpawnDay = currentDay + RANDOM.nextInt(2); // спавн на 3-й или 4-й день
            return;
        }

        if (currentDay >= nextSpawnDay) {
            Player player = level.getRandomPlayer();
            if (player != null) {
                BlockPos spawnPos = findValidSpawnPos(level, player);
                if (spawnPos != null) {
                    DisruptEntity disrupt = TheBrokenScriptRemaked.DISRUPT.get().create(level);
                    if (disrupt != null) {
                        disrupt.moveTo(
                                spawnPos.getX() + 0.5D,
                                spawnPos.getY(),
                                spawnPos.getZ() + 0.5D,
                                RANDOM.nextFloat() * 360F,
                                0
                        );
                        level.addFreshEntity(disrupt);
                        // Следующий спавн через 1-2 дня
                        nextSpawnDay = currentDay + 1 + RANDOM.nextInt(2);
                    }
                }
            }
        }
    }

    private static BlockPos findValidSpawnPos(ServerLevel level, Player player) {
        for (int i = 0; i < 30; i++) {
            double angle = RANDOM.nextDouble() * Math.PI * 2.0;
            double distance = 30.0 + RANDOM.nextDouble() * 20.0;
            int x = (int) (player.getX() + Math.cos(angle) * distance);
            int z = (int) (player.getZ() + Math.sin(angle) * distance);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos basePos = new BlockPos(x, y, z);

            if (level.getBlockState(basePos).isAir() &&
                    level.getBlockState(basePos.above()).isAir() &&
                    level.getBlockState(basePos.above(2)).isAir()) {
                return basePos;
            }
        }
        return null;
    }
}