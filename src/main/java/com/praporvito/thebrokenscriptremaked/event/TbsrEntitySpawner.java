package com.praporvito.thebrokenscriptremaked.event;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.entity.BobickEntity;
import com.praporvito.thebrokenscriptremaked.entity.DisruptEntity;
import com.praporvito.thebrokenscriptremaked.network.BobickSpawnScarePayload;
import com.praporvito.thebrokenscriptremaked.world.MikhailProgress;
import com.praporvito.thebrokenscriptremaked.world.MoonPhaseManager;
import com.praporvito.thebrokenscriptremaked.world.TbsrSpawnProgress;
import com.praporvito.thebrokenscriptremaked.event.CircuitSkinwalkerHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Random;

@EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID)
public class TbsrEntitySpawner {
    private static final Random RANDOM = new Random();

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel().isClientSide() || !(event.getLevel() instanceof ServerLevel level)) return;
        if (level.dimension() != Level.OVERWORLD) return;

        long gameTime = level.getGameTime();
        long currentDay = level.getDayTime() / 24000L;

        // 1. Бобик (каждые 100 тиков)
        if (gameTime % 100 == 0) {
            tickBobick(level, currentDay);
        }

        // 2. Слабый Integrity, Disrupt и Download (каждые 200 тиков)
        if (gameTime % 200 == 0) {
            tickIntegrityWeak(level, currentDay);
            tickDisrupt(level, currentDay);
            tickDownload(level, currentDay);
        }

        // 3. Михаил и TSE Overhaul (каждые 400 тиков)
        if (gameTime % 400 == 0) {
            tickMikhail(level, currentDay);
            tickTseOverhaul(level, currentDay);
        }
    }

    private static void tickBobick(ServerLevel level, long currentDay) {
        if (!MoonPhaseManager.isCorrupted(currentDay)) return;

        TbsrSpawnProgress progress = TbsrSpawnProgress.get(level);
        if (progress.bobickNextDay == -1) {
            progress.bobickNextDay = currentDay + 3 + RANDOM.nextInt(2);
            progress.setDirty();
            return;
        }

        if (currentDay >= progress.bobickNextDay) {
            Player player = level.getRandomPlayer();
            if (player == null) return;

            BlockPos pos = findValidPos(level, player, 45.0, 60.0, 3, false, false);
            if (pos != null) {
                BobickEntity bobick = TheBrokenScriptRemaked.BOBICK.get().create(level);
                if (bobick != null) {
                    bobick.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, RANDOM.nextFloat() * 360F, 0.0F);
                    level.addFreshEntity(bobick);

                    if (player instanceof ServerPlayer sp) {
                        PacketDistributor.sendToPlayer(sp, new BobickSpawnScarePayload());
                    }

                    progress.bobickNextDay = currentDay + 3 + RANDOM.nextInt(2);
                    progress.setDirty();
                }
            }
        }
    }

    private static void tickCircuit(ServerLevel level, long currentDay) {
        if (!MoonPhaseManager.isCorrupted(currentDay)) return;

        Player player = level.getRandomPlayer();
        if (player == null) return;

        // 1. Скинвалкер: случайное заражение ближайшего обычного моба (шанс 3% раз в 10 сек)
        if (RANDOM.nextFloat() < 0.03F) {
            var mobs = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(48.0), m ->
                    !(m instanceof com.praporvito.thebrokenscriptremaked.entity.ITbsLookable)
                            && !(m instanceof com.praporvito.thebrokenscriptremaked.entity.AbstractIntegrityEntity)
                            && !m.getPersistentData().getBoolean(CircuitSkinwalkerHandler.INFECTED_TAG)
            );
            if (!mobs.isEmpty()) {
                Mob victim = mobs.get(RANDOM.nextInt(mobs.size()));
                victim.getPersistentData().putBoolean(CircuitSkinwalkerHandler.INFECTED_TAG, true);
            }
        }

        // 2. Спавн в шахте (если игрок под землёй Y < 50 и не видит небо)
        if (player.getY() < 50 && !level.canSeeSky(player.blockPosition())) {
            boolean alreadyExists = !level.getEntitiesOfClass(
                    com.praporvito.thebrokenscriptremaked.entity.CircuitEntity.class,
                    player.getBoundingBox().inflate(64.0)
            ).isEmpty();
            if (!alreadyExists && RANDOM.nextFloat() < 0.025F) {
                spawnCircuitInCave(level, player);
            }
        }
    }

    public static boolean spawnCircuitInCave(ServerLevel level, Player player) {
        for (int i = 0; i < 40; i++) {
            double angle = RANDOM.nextDouble() * Math.PI * 2.0;
            double dist = 12.0 + RANDOM.nextDouble() * 18.0;
            int x = (int) (player.getX() + Math.cos(angle) * dist);
            int z = (int) (player.getZ() + Math.sin(angle) * dist);
            int y = (int) player.getY() + RANDOM.nextInt(7) - 3;

            BlockPos pos = new BlockPos(x, y, z);
            if (!level.isLoaded(pos) || level.canSeeSky(pos)) continue;
            if (!level.getBlockState(pos.below()).isSolidRender(level, pos.below())) continue;
            if (!level.getBlockState(pos).isAir() || !level.getBlockState(pos.above()).isAir()) continue;

            var circuit = TheBrokenScriptRemaked.CIRCUIT.get().create(level);
            if (circuit != null) {
                circuit.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 0.0F, 0.0F);
                circuit.setCaveMode();
                level.addFreshEntity(circuit);
                return true;
            }
        }
        return false;
    }

    private static void tickDownload(ServerLevel level, long currentDay) {
        if (!MoonPhaseManager.isCorrupted(currentDay)) return;

        Player player = level.getRandomPlayer();
        if (player == null || player.isCreative() || player.isSpectator()) return;

        // Не спавним, если рядом уже есть Download
        boolean alreadyExists = !level.getEntitiesOfClass(
                com.praporvito.thebrokenscriptremaked.entity.DownloadEntity.class,
                player.getBoundingBox().inflate(64.0)
        ).isEmpty();
        if (alreadyExists) return;

        // Редкий шанс: 1.5% каждые 10 секунд (~1 раз в 11 минут)
        if (RANDOM.nextFloat() >= 0.015F) return;

        spawnDownloadBehind(level, player);
    }

    public static boolean spawnDownloadBehind(ServerLevel level, Player player) {
        Vec3 look = player.getLookAngle();
        // Горизонтальный вектор "назад" за спину игрока
        Vec3 back = new Vec3(-look.x, 0.0, -look.z);
        if (back.lengthSqr() < 1.0E-4) {
            double yawRad = Math.toRadians(player.getYRot());
            back = new Vec3(Math.sin(yawRad), 0.0, -Math.cos(yawRad));
        } else {
            back = back.normalize();
        }

        double dist = 4.5 + RANDOM.nextDouble() * 3.5; // 4.5 - 8.0 блоков за спиной
        double sideOffset = (RANDOM.nextDouble() - 0.5) * 2.5; // Небольшое смещение влево/вправо
        Vec3 right = new Vec3(-back.z, 0.0, back.x);

        double spawnX = player.getX() + back.x * dist + right.x * sideOffset;
        double spawnZ = player.getZ() + back.z * dist + right.z * sideOffset;
        double spawnY = player.getY();

        BlockPos checkPos = BlockPos.containing(spawnX, spawnY, spawnZ);
        if (!level.isLoaded(checkPos)) return false;

        var download = TheBrokenScriptRemaked.DOWNLOAD.get().create(level);
        if (download == null) return false;

        download.moveTo(spawnX, spawnY, spawnZ, player.getYRot(), 0.0F);
        level.addFreshEntity(download);
        return true;
    }

    private static void tickIntegrityWeak(ServerLevel level, long currentDay) {
        if (!MoonPhaseManager.isCorrupted(currentDay) || MoonPhaseManager.getCustomMoonPhase(currentDay) < 5) return;

        TbsrSpawnProgress progress = TbsrSpawnProgress.get(level);
        if (progress.integrityNextDay == -1) {
            progress.integrityNextDay = currentDay + 1 + RANDOM.nextInt(2);
            progress.setDirty();
            return;
        }

        if (currentDay >= progress.integrityNextDay) {
            Player player = level.getRandomPlayer();
            if (player == null) return;

            if (spawnEntity(level, player, TheBrokenScriptRemaked.INTEGRITY_WEAK.get(), 100.0, 125.0, 3, false, false, true)) {
                progress.integrityNextDay = currentDay + 1 + RANDOM.nextInt(2);
                progress.setDirty();
            }
        }
    }

    private static void tickDisrupt(ServerLevel level, long currentDay) {
        if (!MoonPhaseManager.isCorrupted(currentDay) || MoonPhaseManager.getCustomMoonPhase(currentDay) < 5) return;

        Player player = level.getRandomPlayer();
        if (player == null) return;

        // Не спавним второго, если один уже есть в радиусе 128 блоков
        boolean alreadyExists = !level.getEntitiesOfClass(
                DisruptEntity.class, player.getBoundingBox().inflate(128.0)
        ).isEmpty();
        if (alreadyExists) return;

        // Шанс 2% каждые 200 тиков (~1 раз в 8 минут)
        if (RANDOM.nextFloat() >= 0.02F) return;

        // Высота проверки = 4 блока
        BlockPos pos = findValidPos(level, player, 35.0, 60.0, 4, false, true);
        if (pos != null) {
            DisruptEntity disrupt = TheBrokenScriptRemaked.DISRUPT.get().create(level);
            if (disrupt != null) {
                disrupt.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, 0.0F, 0.0F);
                disrupt.setHelloMode(RANDOM.nextFloat() < 0.35F);
                level.addFreshEntity(disrupt);
            }
        }
    }
    private static void tickTseOverhaul(ServerLevel level, long currentDay) {
        if (!MoonPhaseManager.isCorrupted(currentDay) || MoonPhaseManager.getCustomMoonPhase(currentDay) < 7) return;

        TbsrSpawnProgress progress = TbsrSpawnProgress.get(level);
        if (progress.tseNextDay == -1) {
            progress.tseNextDay = currentDay + 5 + RANDOM.nextInt(5);
            progress.setDirty();
            return;
        }

        if (currentDay >= progress.tseNextDay) {
            Player player = level.getRandomPlayer();
            if (player == null) return;

            if (spawnEntity(level, player, TheBrokenScriptRemaked.TSE_OVERHAUL.get(), 100.0, 125.0, 3, false, false, false)) {
                progress.tseNextDay = currentDay + 5 + RANDOM.nextInt(5);
                progress.setDirty();
            }
        }
    }

    private static void tickMikhail(ServerLevel level, long day) {
        MikhailProgress progress = MikhailProgress.get(level);
        if (day <= progress.lastProcessedDay) return;
        progress.lastProcessedDay = day;

        Player player = level.getRandomPlayer();
        if (player == null) {
            progress.setDirty();
            return;
        }

        switch (progress.phase) {
            case 0 -> {
                if (!progress.normalSpawned && RANDOM.nextDouble() < 0.5D) {
                    if (spawnEntity(level, player, TheBrokenScriptRemaked.MIKHAIL.get(), 30.0D, 45.0D, 2, true, true, true)) {
                        progress.normalSpawned = true;
                        progress.normalSpawnDay = day;
                    }
                }
            }
            case 1 -> {
                if (day >= progress.damagedSpawnDay) {
                    if (spawnEntity(level, player, TheBrokenScriptRemaked.MIKHAIL_DAMAGED.get(), 45.0D, 65.0D, 4, true, true, true)) {
                        progress.phase = 2;
                        progress.damagedSpawnDay = day;
                    }
                }
            }
            case 2 -> {
                if (day >= progress.damagedSpawnDay + 3L) {
                    if (spawnEntity(level, player, TheBrokenScriptRemaked.MIKHAIL_CORRUPTED.get(), 35.0D, 50.0D, 5, true, true, true)) {
                        progress.phase = 3;
                    }
                }
            }
            default -> {
            }
        }

        progress.setDirty();
    }

    public static boolean spawnEntity(ServerLevel level, Player player, EntityType<? extends Mob> type,
                                      double minDist, double maxDist, int heightBlocks,
                                      boolean onlyAbovePlayer, boolean requireLineOfSight, boolean randomYaw) {
        BlockPos pos = findValidPos(level, player, minDist, maxDist, heightBlocks, onlyAbovePlayer, requireLineOfSight);
        if (pos == null) return false;

        Mob entity = type.create(level);
        if (entity == null) return false;

        float yaw = randomYaw ? RANDOM.nextFloat() * 360.0F : 0.0F;
        entity.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, yaw, 0.0F);
        level.addFreshEntity(entity);
        return true;
    }

    public static BlockPos findValidPos(ServerLevel level, Player player, double minDist, double maxDist,
                                        int heightBlocks, boolean onlyAbovePlayer, boolean requireLineOfSight) {
        Vec3 eye = player.getEyePosition();
        int attempts = requireLineOfSight ? 60 : 30;

        for (int i = 0; i < attempts; i++) {
            double angle = RANDOM.nextDouble() * Math.PI * 2.0;
            double distance = minDist + RANDOM.nextDouble() * (maxDist - minDist);
            int x = (int) (player.getX() + Math.cos(angle) * distance);
            int z = (int) (player.getZ() + Math.sin(angle) * distance);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);

            BlockPos basePos = new BlockPos(x, y, z);
            if (!level.isLoaded(basePos)) continue;
            if (onlyAbovePlayer && y < player.getY()) continue;

            boolean clear = true;
            for (int h = 0; h < heightBlocks; h++) {
                if (!level.getBlockState(basePos.above(h)).isAir()) {
                    clear = false;
                    break;
                }
            }
            if (!clear) continue;

            if (requireLineOfSight) {
                Vec3 target = new Vec3(basePos.getX() + 0.5D, basePos.getY() + heightBlocks * 0.5D, basePos.getZ() + 0.5D);
                ClipContext clip = new ClipContext(eye, target, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player);
                if (level.clip(clip).getType() != HitResult.Type.MISS) continue;
            }

            return basePos;
        }
        return null;
    }
}
