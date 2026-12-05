package com.praporvito.thebrokenscriptremaked.command;

import com.mojang.brigadier.CommandDispatcher;
import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.entity.DisruptEntity;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Random;

@EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID)
public class DisruptCommand {

    private static final Random RANDOM = new Random();

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(
                Commands.literal("disrupt")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("spawn")
                                .executes(context -> spawnDisrupt(context.getSource(), false))
                                .then(Commands.literal("hello")
                                        .executes(context -> spawnDisrupt(context.getSource(), true))
                                )
                        )
        );
    }

    private static int spawnDisrupt(CommandSourceStack source, boolean helloMode) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("§cЭту команду можно использовать только игроку!"));
            return 0;
        }

        ServerLevel level = (ServerLevel) player.level();
        BlockPos spawnPos = findValidSpawnPos(level, player);

        if (spawnPos == null) {
            source.sendFailure(Component.literal("§cНе удалось найти свободное место в радиусе 20-35 блоков."));
            return 0;
        }

        DisruptEntity disrupt = TheBrokenScriptRemaked.DISRUPT.get().create(level);
        if (disrupt == null) {
            source.sendFailure(Component.literal("§cНе удалось создать DisruptEntity."));
            return 0;
        }

        disrupt.moveTo(
                spawnPos.getX() + 0.5D,
                spawnPos.getY(),
                spawnPos.getZ() + 0.5D,
                RANDOM.nextFloat() * 360F,
                0.0F
        );

        level.addFreshEntity(disrupt);

        if (helloMode) {
            disrupt.spawnInHelloMode(player);
            source.sendSuccess(() -> Component.literal("§4DisruptEntity заспавнен в режиме §eHELLO"), false);
        } else {
            source.sendSuccess(() -> Component.literal("§4DisruptEntity заспавнен в режиме §cSTALK"), false);
        }

        return 1;
    }

    private static BlockPos findValidSpawnPos(ServerLevel level, ServerPlayer player) {
        for (int i = 0; i < 30; i++) {
            double angle = RANDOM.nextDouble() * Math.PI * 2.0;
            double distance = 20.0 + RANDOM.nextDouble() * 15.0;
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