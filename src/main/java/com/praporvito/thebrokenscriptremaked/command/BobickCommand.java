package com.praporvito.thebrokenscriptremaked.command;

import com.mojang.brigadier.CommandDispatcher;
import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.entity.BobickEntity;
import com.praporvito.thebrokenscriptremaked.network.BobickSpawnScarePayload;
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
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Random;

@EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID)
public class BobickCommand {
    private static final Random RANDOM = new Random();

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(
                Commands.literal("bobick")
                        .requires(source -> source.hasPermission(2))
                        .executes(context -> spawnBobick(context.getSource()))
        );
    }

    private static int spawnBobick(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal("§cЭту команду можно использовать только игроку!"));
            return 0;
        }

        ServerLevel level = (ServerLevel) player.level();

        // Ищем точку для спавна (45-60 блоков)
        BlockPos spawnPos = findValidSpawnPos(level, player);

        if (spawnPos == null) {
            source.sendFailure(Component.literal("§cНе удалось найти свободное место в радиусе 45-60 блоков. Попробуйте выйти на открытое пространство."));
            return 0;
        }

        // Создаем Бобика
        BobickEntity bobick = TheBrokenScriptRemaked.BOBICK.get().create(level);
        if (bobick != null) {
            bobick.moveTo(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D, RANDOM.nextFloat() * 360F, 0.0F);
            level.addFreshEntity(bobick);
            if (player instanceof ServerPlayer sp) {
                PacketDistributor.sendToPlayer(sp, new BobickSpawnScarePayload());
            }

            level.playSound(null, spawnPos, com.praporvito.thebrokenscriptremaked.sound.ModSounds.BOBICK_SPAWN.get(), net.minecraft.sounds.SoundSource.HOSTILE, 1.0F, 1.0F);

            source.sendSuccess(() -> Component.literal("§4Бобик призван на расстоянии..."), false);
            return 1;
        }

        return 0;
    }

    private static BlockPos findValidSpawnPos(ServerLevel level, ServerPlayer player) {
        // Пытаемся найти место 20 раз
        for (int i = 0; i < 20; i++) {
            // Случайный угол по кругу (от 0 до 360 градусов)
            double angle = RANDOM.nextDouble() * Math.PI * 2.0;
            // Случайное расстояние от 45 до 60 блоков
            double distance = 45.0 + RANDOM.nextDouble() * 15.0;

            // Вычисляем координаты X и Z по тригонометрии
            int x = (int) (player.getX() + Math.cos(angle) * distance);
            int z = (int) (player.getZ() + Math.sin(angle) * distance);

            // Получаем высоту поверхности в этой точке (ищем верхний твердый блок)
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos basePos = new BlockPos(x, y, z);

            // Проверяем, что на этом месте есть воздух для его 2.5-блочной тушки
            if (level.getBlockState(basePos).isAir() &&
                    level.getBlockState(basePos.above()).isAir() &&
                    level.getBlockState(basePos.above(2)).isAir()) {
                return basePos;
            }
        }
        return null; // Если за 20 попыток не нашли ровное место
    }
}