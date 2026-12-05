package com.praporvito.thebrokenscriptremaked.world;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.entity.DisruptEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

@EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID)
public class NbtMazeManager {
    private static final Map<UUID, Integer> timers = new HashMap<>();
    private static final Set<UUID> spawnedInitial = new HashSet<>();
    private static final Random random = new Random();

    private static final ResourceLocation DIM_ID =
            ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "nbt_maze");

    private static final List<String> WHISPERS = List.of(
            "§8<null> keep walking.",
            "§8<null> check every door.",
            "§8<null> he is in the corridor.",
            "§8<000> there is a hole in the floor.",
            "§c[ERROR] Sector loop detected."
    );

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        if (!player.level().dimension().location().equals(DIM_ID)) {
            timers.remove(player.getUUID());
            spawnedInitial.remove(player.getUUID());
            return;
        }

        ServerLevel level = (ServerLevel) player.level();
        int time = timers.getOrDefault(player.getUUID(), 0) + 1;
        timers.put(player.getUUID(), time);

        // 1. ВЫХОД: игрок прыгнул в крестообразный пролом в бедроке и упал ниже Y = -5
        if (player.getY() < -5.0) {
            player.fallDistance = 0.0F;
            timers.remove(player.getUUID());
            spawnedInitial.remove(player.getUUID());

            ServerLevel overworld = player.server.overworld();
            BlockPos spawnPos = overworld.getSharedSpawnPos();
            player.teleportTo(overworld, spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, player.getYRot(), player.getXRot());
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, false, false, false));
            player.sendSystemMessage(Component.literal("§cYOU WILL BECOME ONE OF US-S-S-S"));
            return;
        }

        // 2. Спавн Disrupt в самом начале (строго 1 на всё измерение)
        if (time >= 20 && !spawnedInitial.contains(player.getUUID())) {
            boolean alreadyExistsInDim = level.getEntities(TheBrokenScriptRemaked.DISRUPT.get(), entity -> entity.isAlive()).size() > 0;

            if (!alreadyExistsInDim) {
                BlockPos spawnPos = findCorridorSpawnPos(level, player);
                if (spawnPos != null) {
                    DisruptEntity disrupt = TheBrokenScriptRemaked.DISRUPT.get().create(level);
                    if (disrupt != null) {
                        disrupt.moveTo(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D, random.nextFloat() * 360F, 0);
                        level.addFreshEntity(disrupt);
                    }
                }
            }
            spawnedInitial.add(player.getUUID());
        }

        // 3. Редкие шаги за спиной (раз в 1.5 минуты = 1800 тиков)
        if (time % 1800 == 0) {
            Vec3 behind = player.position().subtract(player.getLookAngle().scale(3.0));
            level.playSound(null, BlockPos.containing(behind), SoundEvents.WOOD_STEP, SoundSource.HOSTILE, 0.9F, 0.6F);
        }

        // 4. Редкий звук ломания блока неподалёку (раз в 2 минуты = 2400 тиков)
        if (time % 2400 == 0) {
            int dx = (random.nextBoolean() ? 1 : -1) * (5 + random.nextInt(5));
            int dz = (random.nextBoolean() ? 1 : -1) * (5 + random.nextInt(5));
            BlockPos soundPos = player.blockPosition().offset(dx, 0, dz);
            var breakSound = random.nextBoolean() ? SoundEvents.WOOD_BREAK : SoundEvents.STONE_BREAK;
            level.playSound(null, soundPos, breakSound, SoundSource.BLOCKS, 0.85F, 0.7F);
        }

        // 5. Редкий шёпот в чат (раз в 2.5 минуты = 3000 тиков)
        if (time % 3000 == 0) {
            player.sendSystemMessage(Component.literal(WHISPERS.get(random.nextInt(WHISPERS.size()))));
        }
    }

    private static BlockPos findCorridorSpawnPos(ServerLevel level, ServerPlayer player) {
        for (int i = 0; i < 30; i++) {
            // Спавним в 18-26 блоках по оси Z в коридоре, чтобы он сразу начал ползти к игроку
            int offsetZ = (random.nextBoolean() ? 1 : -1) * (18 + random.nextInt(9));
            int z = (int) Math.floor(player.getZ()) + offsetZ;

            int x = (int) Math.floor(player.getX());
            int y = 2;

            BlockPos basePos = new BlockPos(x, y, z);

            boolean hasFloor = !level.getBlockState(basePos.below()).isAir() && !level.getBlockState(basePos.below()).is(Blocks.BEDROCK);
            boolean hasSpace = level.getBlockState(basePos).isAir()
                    && level.getBlockState(basePos.above()).isAir();

            if (hasFloor && hasSpace) {
                return basePos;
            }
        }
        return null;
    }
}
