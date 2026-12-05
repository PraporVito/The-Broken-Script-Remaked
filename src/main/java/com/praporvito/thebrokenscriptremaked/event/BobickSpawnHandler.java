package com.praporvito.thebrokenscriptremaked.event;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.entity.BobickEntity;
import com.praporvito.thebrokenscriptremaked.network.BobickSpawnScarePayload;
import com.praporvito.thebrokenscriptremaked.world.MoonPhaseManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Random;

@EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID)
public class BobickSpawnHandler {
    private static final Random RANDOM = new Random();
    private static long nextSpawnDay = -1;

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel().isClientSide() || !(event.getLevel() instanceof ServerLevel level)) return;

        // Натуральный спавн работает ТОЛЬКО в обычном мире (Overworld)
        if (level.dimension() != Level.OVERWORLD) return;

        if (level.getGameTime() % 100 != 0) return;

        long currentDay = level.getDayTime() / 24000L;

        if (MoonPhaseManager.isCorrupted(currentDay)) {
            if (nextSpawnDay == -1) {
                nextSpawnDay = currentDay + 3 + RANDOM.nextInt(2);
                return;
            }

            if (currentDay >= nextSpawnDay) {
                Player player = level.getRandomPlayer();
                if (player != null) {
                    BlockPos spawnPos = findValidSpawnPos(level, player);

                    if (spawnPos != null) {
                        BobickEntity bobick = TheBrokenScriptRemaked.BOBICK.get().create(level);
                        if (bobick != null) {
                            bobick.moveTo(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D, RANDOM.nextFloat() * 360F, 0);
                            level.addFreshEntity(bobick);

                            if (player instanceof ServerPlayer sp) {
                                PacketDistributor.sendToPlayer(sp, new BobickSpawnScarePayload());
                            }

                            nextSpawnDay = currentDay + 3 + RANDOM.nextInt(2);
                        }
                    }
                }
            }
        }
    }

    private static BlockPos findValidSpawnPos(ServerLevel level, Player player) {
        for (int i = 0; i < 20; i++) {
            double angle = RANDOM.nextDouble() * Math.PI * 2.0;
            double distance = 45.0 + RANDOM.nextDouble() * 15.0;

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
