package com.praporvito.thebrokenscriptremaked.command;

import com.mojang.brigadier.CommandDispatcher;
import com.praporvito.thebrokenscriptremaked.entity.IntegrityBossEntity;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.List;

@EventBusSubscriber
public class BossCommand {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(
                Commands.literal("integrity")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("2").executes(ctx -> setPhase(ctx.getSource(), 2)))
                        .then(Commands.literal("3").executes(ctx -> setPhase(ctx.getSource(), 3)))
                        .then(Commands.literal("4").executes(ctx -> setPhase(ctx.getSource(), 4)))
                        .then(Commands.literal("5").executes(ctx -> setPhase(ctx.getSource(), 5)))
                        // КОМАНДЫ ДЛЯ ТЕСТА АБИЛОК
                        .then(Commands.literal("skill1").executes(ctx -> testSkill(ctx.getSource(), 1)))
                        .then(Commands.literal("skill2").executes(ctx -> testSkill(ctx.getSource(), 2)))
                        .then(Commands.literal("skill3").executes(ctx -> testSkill(ctx.getSource(), 3)))
        );
    }

    private static int setPhase(CommandSourceStack source, int phase) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;

        List<IntegrityBossEntity> bosses = player.level().getEntitiesOfClass(IntegrityBossEntity.class, player.getBoundingBox().inflate(100.0));
        if (bosses.isEmpty()) {
            source.sendFailure(Component.literal("Босс Integrity не найден."));
            return 0;
        }

        bosses.get(0).forcePhase(phase);
        source.sendSuccess(() -> Component.literal("Integrity переведён в фазу " + phase), false);
        return 1;
    }

    private static int testSkill(CommandSourceStack source, int skill) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;

        List<IntegrityBossEntity> bosses = player.level().getEntitiesOfClass(IntegrityBossEntity.class, player.getBoundingBox().inflate(100.0));
        if (bosses.isEmpty()) {
            source.sendFailure(Component.literal("Босс Integrity не найден."));
            return 0;
        }

        bosses.get(0).forceSkill(skill);
        source.sendSuccess(() -> Component.literal("Запущена способность " + skill), false);
        return 1;
    }
}