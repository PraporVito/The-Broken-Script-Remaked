package com.praporvito.thebrokenscriptremaked.command;

import com.mojang.brigadier.CommandDispatcher;
import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.world.StructureSpawner;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID)
public class StructureCommand {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(
                Commands.literal("rollstructure")
                        .requires(source -> source.hasPermission(2))
                        .executes(context -> rollStructure(context.getSource()))
        );
    }

    // В файле StructureCommand.java замени метод rollStructure на этот:
    private static int rollStructure(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;

        ServerLevel level = (ServerLevel) player.level();

        // Передаем позицию игрока, генератор сам найдет площадку в радиусе 100 блоков
        boolean success = StructureSpawner.spawnRandomStructure(level, player.blockPosition());

        if (success) {
            source.sendSuccess(() -> Component.literal("§aСтруктура встроена в ландшафт (радиус 100 блоков)."), false);
        } else {
            source.sendFailure(Component.literal("§cНе удалось найти ровную площадку. Попробуйте уйти с гор."));
        }
        return 1;
    }
}