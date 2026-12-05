package com.praporvito.thebrokenscriptremaked.world;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.entity.BobickEntity;
import com.praporvito.thebrokenscriptremaked.network.BobickSpawnScarePayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

@EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID)
public class MazeTimerManager {
    private static final Map<UUID, Integer> timers = new HashMap<>();
    private static final Map<UUID, Integer> nextSpawnTimers = new HashMap<>();
    private static final Random random = new Random();

    private static final List<String[]> SIGN_TEXTS = List.of(
            new String[]{"", "HE IS", "ALREADY HERE", ""},
            new String[]{"DON'T TURN", "AROUND", "HE IS WATCHING", ""},
            new String[]{"RUN", "RUN", "RUN", "RUN"},
            new String[]{"THERE IS", "NO EXIT", "ONLY WALLS", ""},
            new String[]{"DO YOU HEAR", "THOSE STEPS?", "IT'S NOT YOU", ""},
            new String[]{"null", "error_404", "world.corrupted", "wake_up"},
            new String[]{"I WAS HERE", "BEFORE YOU", "I STAYED", "FOREVER"},
            new String[]{"DON'T LOOK", "INTO HIS EYES", "DON'T LOOK", ""},
            new String[]{"TOO LATE", "TO GO BACK", "NOW", ""},
            new String[]{"THE WALLS", "NEED", "NEW FLESH", ""},
            new String[]{"YOU ARE WALKING", "IN CIRCLES", "WE SEE YOU", ""},
            new String[]{"NOT MUCH", "TIME LEFT", "FOR YOU", ""},
            new String[]{"DON'T TRUST", "YOUR OWN", "EYES", ""},
            new String[]{"HE COMES", "WHEN YOU", "LOOK AWAY", ""},
            new String[]{"HELP", "HELP", "HELP", "ME"},
            new String[]{"THIS WORLD", "IS BROKEN", "JUST LIKE YOU", ""},
            new String[]{"WAKE UP", "IT'S NOT A GAME", "WAKE UP", ""},
            new String[]{"BOBICK", "IS CLOSE", "HIDE NOW", ""},
            new String[]{"SOMEONE IS", "STANDING", "BEHIND YOU", ""},
            new String[]{"01001110", "01010101", "01001100", "01001100"}
    );

    public static void startTimer(ServerPlayer player) {
        timers.put(player.getUUID(), 0);
        nextSpawnTimers.put(player.getUUID(), 1800 + random.nextInt(600));
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (player.level().dimension().location().equals(ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "labyrinth"))) {
                int time = timers.getOrDefault(player.getUUID(), 0) + 1;
                timers.put(player.getUUID(), time);

                if (!nextSpawnTimers.containsKey(player.getUUID())) {
                    nextSpawnTimers.put(player.getUUID(), 1800 + random.nextInt(600));
                }

                int maxTime = 2400 + (Math.abs(player.getUUID().hashCode()) % 2400);

                if (time > maxTime) {
                    timers.remove(player.getUUID());
                    nextSpawnTimers.remove(player.getUUID());

                    if (random.nextInt(100) < 15) {
                        ServerLevel overworld = player.server.overworld();
                        BlockPos spawnPos = overworld.getSharedSpawnPos();
                        player.teleportTo(overworld, spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, player.getYRot(), player.getXRot());
                        player.sendSystemMessage(Component.literal("§cЛабиринт отпустил тебя... но он всё ещё здесь."));
                    } else {
                        ResourceKey<Level> nbtMazeKey = ResourceKey.create(
                                Registries.DIMENSION,
                                ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "nbt_maze")
                        );
                        ServerLevel nbtMazeLevel = player.server.getLevel(nbtMazeKey);

                        if (nbtMazeLevel != null) {
                            player.teleportTo(nbtMazeLevel, 8.0, 2.0, 4.0, player.getYRot(), player.getXRot());
                            player.sendSystemMessage(Component.literal("§4ERROR: Corrupted sector loaded. Find the breach."));
                        } else {
                            ServerLevel overworld = player.server.overworld();
                            BlockPos spawnPos = overworld.getSharedSpawnPos();
                            player.teleportTo(overworld, spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, player.getYRot(), player.getXRot());
                        }
                    }
                } else {
                    ServerLevel level = (ServerLevel) player.level();

                    if (time % 200 == 0) {
                        tryPlaceCreepySign(level, player);
                    }

                    int nextSpawn = nextSpawnTimers.get(player.getUUID());

                    if (time >= nextSpawn) {
                        long bobickCount = level.getEntitiesOfClass(BobickEntity.class, player.getBoundingBox().inflate(80)).size();

                        if (bobickCount == 0) {
                            BlockPos spawnPos = findValidSpawnPos(level, player);

                            if (spawnPos != null) {
                                BobickEntity bobick = TheBrokenScriptRemaked.BOBICK.get().create(level);
                                if (bobick != null) {
                                    bobick.moveTo(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D, random.nextFloat() * 360F, 0);
                                    level.addFreshEntity(bobick);
                                    PacketDistributor.sendToPlayer(player, new BobickSpawnScarePayload());
                                }
                            }
                        }

                        nextSpawnTimers.put(player.getUUID(), time + 2400 + random.nextInt(2400));
                    }
                }
            } else {
                timers.remove(player.getUUID());
                nextSpawnTimers.remove(player.getUUID());
            }
        }
    }
    private static void tryPlaceCreepySign(ServerLevel level, ServerPlayer player) {
        Direction[] horizontals = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};

        for (int i = 0; i < 35; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double distance = 8.0 + random.nextDouble() * 18.0;

            int x = (int) Math.floor(player.getX() + Math.cos(angle) * distance);
            int z = (int) Math.floor(player.getZ() + Math.sin(angle) * distance);
            int y = 3;

            BlockPos airPos = new BlockPos(x, y, z);

            if (!level.getBlockState(airPos).isAir()) continue;

            for (Direction dir : horizontals) {
                BlockPos wallPos = airPos.relative(dir);
                if (level.getBlockState(wallPos).is(Blocks.COBBLESTONE)) {
                    Direction facing = dir.getOpposite();
                    BlockState signState = Blocks.OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, facing);

                    level.setBlock(airPos, signState, 3);

                    if (level.getBlockEntity(airPos) instanceof SignBlockEntity signEntity) {
                        String[] lines = SIGN_TEXTS.get(random.nextInt(SIGN_TEXTS.size()));
                        SignText text = new SignText()
                                .setMessage(0, Component.literal(lines[0]))
                                .setMessage(1, Component.literal(lines[1]))
                                .setMessage(2, Component.literal(lines[2]))
                                .setMessage(3, Component.literal(lines[3]));

                        signEntity.setText(text, true);
                        signEntity.setChanged();
                        level.sendBlockUpdated(airPos, signState, signState, 3);
                    }
                    return;
                }
            }
        }
    }

    private static BlockPos findValidSpawnPos(ServerLevel level, ServerPlayer player) {
        for (int i = 0; i < 30; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double distance = 22.0 + random.nextDouble() * 10.0;

            int x = (int) Math.floor(player.getX() + Math.cos(angle) * distance);
            int z = (int) Math.floor(player.getZ() + Math.sin(angle) * distance);
            int y = 2;

            BlockPos basePos = new BlockPos(x, y, z);

            boolean validFloor = level.getBlockState(basePos.below()).is(Blocks.SMOOTH_STONE);
            boolean validCeiling = level.getBlockState(new BlockPos(x, 7, z)).is(Blocks.STONE);

            boolean hasSpace = isFreeColumn(level, basePos) &&
                    isFreeColumn(level, basePos.north()) &&
                    isFreeColumn(level, basePos.south()) &&
                    isFreeColumn(level, basePos.east()) &&
                    isFreeColumn(level, basePos.west());

            if (validFloor && validCeiling && hasSpace) {
                return basePos;
            }
        }
        return null;
    }

    private static boolean isFreeColumn(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).isAir() &&
                level.getBlockState(pos.above()).isAir() &&
                level.getBlockState(pos.above(2)).isAir();
    }
}
