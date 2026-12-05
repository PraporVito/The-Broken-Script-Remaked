package com.praporvito.thebrokenscriptremaked.command;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.lang.reflect.Field;

@EventBusSubscriber
public class LanCommand {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(
                Commands.literal("lan")
                        .executes(context -> openToLan(context.getSource()))
        );
    }

    private static int openToLan(CommandSourceStack source) {
        Minecraft mc = Minecraft.getInstance();
        var server = mc.getSingleplayerServer();

        if (server == null) {
            source.sendFailure(Component.literal("§cЭту команду можно использовать только в одиночной игре!"));
            return 0;
        }

        try {
            // Магия рефлексии: достаем приватное поле onlineMode и выключаем его
            Field onlineModeField = server.getClass().getSuperclass().getDeclaredField("onlineMode");
            onlineModeField.setAccessible(true);
            onlineModeField.setBoolean(server, false);

            // Публикуем сервер
            boolean success = server.publishServer(GameType.SURVIVAL, false, 25565);

            if (success) {
                source.sendSuccess(() -> Component.literal("§aМир открыт для сети. Порт: 25565"), false);
                return 1;
            } else {
                source.sendFailure(Component.literal("§cНе удалось открыть мир. Порт 25565 занят?"));
                return 0;
            }
        } catch (Exception e) {
            e.printStackTrace();
            source.sendFailure(Component.literal("§cОшибка при открытии: " + e.getMessage()));
            return 0;
        }
    }
}