package com.praporvito.thebrokenscriptremaked.command;

import com.mojang.brigadier.CommandDispatcher;
import com.praporvito.thebrokenscriptremaked.mixin.LevelSettingsAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.storage.PrimaryLevelData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@EventBusSubscriber
public class CheatCommand {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(
                Commands.literal("cheats")
                        .executes(context -> enableCheats(context.getSource()))
        );
    }

    private static int enableCheats(CommandSourceStack source) {
        Minecraft mc = Minecraft.getInstance();
        MinecraftServer server = mc.getSingleplayerServer();

        if (server == null) {
            source.sendFailure(Component.literal("§cЭту команду можно использовать только в одиночной игре!"));
            return 0;
        }

        if (server.getWorldData().isAllowCommands()) {
            source.sendSuccess(() -> Component.literal("§eЧиты уже включены!"), false);
            return 1;
        }

        try {
            // 1. Меняем флаг в настройках мира
            if (server.getWorldData() instanceof PrimaryLevelData primaryLevelData) {
                LevelSettings settings = primaryLevelData.getLevelSettings();
                // Предупреждение о возможном ClassCastException можно игнорировать,
                // так как settings гарантированно является инстансом LevelSettings
                ((LevelSettingsAccessor) (Object) settings).setAllowCommands(true);
            }

            // 2. Выдаем права оператора (это и есть включение читов)
            ServerPlayer player = source.getPlayer();
            if (player != null) {
                // Добавляем игрока в список операторов
                server.getPlayerList().op(player.getGameProfile());

                // Принудительно обновляем права, чтобы клиент сразу увидел команды
                server.getPlayerList().sendPlayerPermissionLevel(player);
            }

            source.sendSuccess(() -> Component.literal("§aЧиты успешно включены! Вам выданы права оператора."), false);
            return 1;
        } catch (Exception e) {
            source.sendFailure(Component.literal("§cОшибка при включении читов: " + e.getMessage()));
            return 0;
        }
    }
}