package com.praporvito.thebrokenscriptremaked.event;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.entity.CircuitEntity;
import com.praporvito.thebrokenscriptremaked.util.EntityVisionUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID)
public class CircuitSkinwalkerHandler {
    public static final String INFECTED_TAG = "tbsr_circuit_infected";

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide()) return;
        if (!mob.getPersistentData().getBoolean(INFECTED_TAG)) return;

        Player nearest = mob.level().getNearestPlayer(mob, 48.0);
        if (nearest == null || !nearest.isAlive()) return;

        RandomSource rand = mob.getRandom();
        int ticks = mob.tickCount;

        // 1. Циклы поведения (каждые 100 тиков = 5 секунд): то замирает и пялится, то преследует
        int cycle = ticks % 100;
        if (cycle < 55) {
            // Замирает как статуя и сверлит игрока взглядом
            mob.getNavigation().stop();
            mob.setDeltaMovement(0.0, mob.getDeltaMovement().y, 0.0);
            EntityVisionUtil.faceTarget(mob, nearest);
            mob.getLookControl().setLookAt(nearest, 180.0F, 180.0F);
        } else {
            // Навязчиво идёт за игроком (даже если это мирная корова/овца)
            if (ticks % 10 == 0) {
                mob.getNavigation().moveTo(nearest, 1.15D);
            }
        }

        // 2. Резкие конвульсии головы и микро-рывки телом (сломанная анимация)
        if (ticks % 17 == 0 || rand.nextFloat() < 0.04F) {
            float twitchYaw = mob.getYRot() + (rand.nextFloat() - 0.5F) * 160.0F;
            float twitchPitch = (rand.nextFloat() - 0.5F) * 120.0F;
            mob.setYHeadRot(twitchYaw);
            mob.setXRot(twitchPitch);

            // Резкий рывок в случайную сторону или микро-подпрыгивание
            if (mob.onGround() && rand.nextFloat() < 0.45F) {
                mob.setDeltaMovement(
                        (rand.nextDouble() - 0.5) * 0.45,
                        0.22 + rand.nextDouble() * 0.15,
                        (rand.nextDouble() - 0.5) * 0.45
                );
                mob.hurtMarked = true;
            }
        }

        // 3. Жуткие искажённые звуки моба (слишком низкий или писклявый голос)
        if (ticks % 65 == 0 && rand.nextFloat() < 0.65F) {
            float cursedPitch = rand.nextBoolean() ? 0.35F : 1.85F;
            mob.level().playSound(
                    null,
                    mob.blockPosition(),
                    SoundEvents.GENERIC_HURT,
                    SoundSource.HOSTILE,
                    0.4F,
                    cursedPitch
            );
            mob.playAmbientSound();
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide() || !(entity.level() instanceof ServerLevel level)) return;

        if (entity.getPersistentData().getBoolean(INFECTED_TAG)) {
            entity.getPersistentData().remove(INFECTED_TAG);

            CircuitEntity circuit = TheBrokenScriptRemaked.CIRCUIT.get().create(level);
            if (circuit != null) {
                circuit.moveTo(entity.getX(), entity.getY(), entity.getZ(), entity.getYRot(), 0.0F);
                circuit.setAiState(CircuitEntity.STATE_ANGRY);
                level.addFreshEntity(circuit);
                level.playSound(null, entity.blockPosition(), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.HOSTILE, 1.5F, 0.5F);
            }
        }
    }
}
