package com.praporvito.thebrokenscriptremaked.command;

import com.mojang.brigadier.CommandDispatcher;
import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.entity.IntegrityWeakEntity;
import com.praporvito.thebrokenscriptremaked.entity.MikhailCorruptedEntity;
import com.praporvito.thebrokenscriptremaked.entity.MikhailDamagedEntity;
import com.praporvito.thebrokenscriptremaked.entity.MikhailEntity;
import com.praporvito.thebrokenscriptremaked.entity.TseOverhaulEntity;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Random;

@EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID)
public class EntitySpawnCommand {
    private static final Random RANDOM = new Random();

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(
                Commands.literal("spawnweak")
                        .requires(source -> source.hasPermission(2))
                        .executes(context -> spawnWeak(context.getSource()))
        );

        dispatcher.register(
                Commands.literal("spawntse")
                        .requires(source -> source.hasPermission(2))
                        .executes(context -> spawnTse(context.getSource()))
        );

        dispatcher.register(
                Commands.literal("spawnmikhail")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("normal")
                                .executes(context -> spawnMikhail(context.getSource(),
                                        TheBrokenScriptRemaked.MIKHAIL.get(), 60.0, 90.0, 2, 0)))
                        .then(Commands.literal("damaged")
                                .executes(context -> spawnMikhail(context.getSource(),
                                        TheBrokenScriptRemaked.MIKHAIL_DAMAGED.get(), 70.0, 100.0, 4, 1)))
                        .then(Commands.literal("corrupted")
                                .executes(context -> spawnMikhail(context.getSource(),
                                        TheBrokenScriptRemaked.MIKHAIL_CORRUPTED.get(), 35.0, 50.0, 5, 2)))
        );
    }

    private static int spawnMikhail(CommandSourceStack source, EntityType<? extends Mob> type,
                                    double minDist, double maxDist, int heightBlocks, int variant) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("§cТолько для игроков!"));
            return 0;
        }

        ServerLevel level = (ServerLevel) player.level();
        BlockPos spawnPos = findSpawnPos(level, player, minDist, maxDist);
        if (spawnPos == null || !hasSpace(level, spawnPos, heightBlocks)) {
            source.sendFailure(Component.literal("§cНе удалось найти место для спавна."));
            return 0;
        }

        Mob entity = type.create(level);
        if (entity == null) return 0;

        entity.moveTo(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D,
                RANDOM.nextFloat() * 360F, 0.0F);
        if (entity instanceof MikhailCorruptedEntity corrupted) {
            corrupted.setVariant(variant % 2);
        }
        level.addFreshEntity(entity);

        String name = switch (variant) {
            case 1 -> "Mikhail Damaged";
            case 2 -> "Mikhail Corrupted";
            default -> "Mikhail";
        };
        source.sendSuccess(() -> Component.literal("§a" + name + " заспавнен."), false);
        return 1;
    }

    private static boolean hasSpace(ServerLevel level, BlockPos basePos, int heightBlocks) {
        for (int h = 0; h < heightBlocks; h++) {
            if (!level.getBlockState(basePos.above(h)).isAir()) return false;
        }
        return true;
    }

    private static int spawnWeak(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("§cТолько для игроков!"));
            return 0;
        }

        ServerLevel level = (ServerLevel) player.level();
        BlockPos spawnPos = findSpawnPos(level, player, 10.0, 25.0);
        if (spawnPos == null) {
            source.sendFailure(Component.literal("§cНе удалось найти место для спавна."));
            return 0;
        }

        IntegrityWeakEntity entity = TheBrokenScriptRemaked.INTEGRITY_WEAK.get().create(level);
        if (entity != null) {
            entity.moveTo(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D,
                    RANDOM.nextFloat() * 360F, 0.0F);
            level.addFreshEntity(entity);
            source.sendSuccess(() -> Component.literal("§aIntegrity Weak заспавнен."), false);
            return 1;
        }
        return 0;
    }

    private static int spawnTse(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("§cТолько для игроков!"));
            return 0;
        }

        ServerLevel level = (ServerLevel) player.level();
        BlockPos spawnPos = findSpawnPos(level, player, 150.0, 200.0);
        if (spawnPos == null) {
            source.sendFailure(Component.literal("§cНе удалось найти место для спавна."));
            return 0;
        }

        TseOverhaulEntity entity = TheBrokenScriptRemaked.TSE_OVERHAUL.get().create(level);
        if (entity != null) {
            entity.moveTo(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D, 0, 0);
            level.addFreshEntity(entity);
            source.sendSuccess(() -> Component.literal("§aTSE Overhaul заспавнен."), false);
            return 1;
        }
        return 0;
    }

    private static BlockPos findSpawnPos(ServerLevel level, ServerPlayer player, double minDist, double maxDist) {
        for (int i = 0; i < 30; i++) {
            double angle = RANDOM.nextDouble() * Math.PI * 2.0;
            double distance = minDist + RANDOM.nextDouble() * (maxDist - minDist);
            int x = (int) (player.getX() + Math.cos(angle) * distance);
            int z = (int) (player.getZ() + Math.sin(angle) * distance);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos basePos = new BlockPos(x, y, z);
            if (level.getBlockState(basePos).isAir()
                    && level.getBlockState(basePos.above()).isAir()
                    && level.getBlockState(basePos.above(2)).isAir()) {
                return basePos;
            }
        }
        return null;
    }
}