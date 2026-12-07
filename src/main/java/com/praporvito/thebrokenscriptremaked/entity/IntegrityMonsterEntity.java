package com.praporvito.thebrokenscriptremaked.entity;

import com.praporvito.thebrokenscriptremaked.block.ModBlocks;
import com.praporvito.thebrokenscriptremaked.network.BobickCrashPayload;
import com.praporvito.thebrokenscriptremaked.sound.ModSounds;
import com.praporvito.thebrokenscriptremaked.util.BanUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.TickTask;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class IntegrityMonsterEntity extends AbstractIntegrityEntity implements ITbsLookable {
    private final Set<UUID> caughtPlayers = new HashSet<>();

    private boolean isChasing = false;
    private int chaseTimer = 0;
    private int soundTimer = 0;
    private boolean hasRolledDice = false;
    private int blockPlaceTimer = 0;
    private boolean hasPlayedChaseSound = false;
    private boolean hasPlayedCrunchSound = false;

    public IntegrityMonsterEntity(EntityType<? extends AbstractIntegrityEntity> entityType, Level level) {
        super(entityType, level);
        this.setPersistenceRequired();
        this.getNavigation().setCanFloat(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 200.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.4F)
                .add(Attributes.FOLLOW_RANGE, 64.0D)
                .add(Attributes.STEP_HEIGHT, 3.0F)
                .add(Attributes.ATTACK_DAMAGE, 1000.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    public boolean isBoss() { return false; }

    @Override
    public void onPlayerLookedAt(Player player, boolean isDirectLook) {
        if (this.level().isClientSide) return;
        // Реагируем только на ПРЯМОЙ взгляд
        if (isDirectLook && !isChasing && !hasRolledDice) {
            hasRolledDice = true;
            if (player instanceof ServerPlayer sp) {
                rollDice(sp);
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;

        Player player = this.level().getNearestPlayer(this, 64.0D);
        if (player == null) return;
        if (!(player instanceof ServerPlayer sp)) return;

        double dx = sp.getX() - this.getX();
        double dz = sp.getZ() - this.getZ();
        float yaw = (float)(Mth.atan2(dz, dx) * (180F / (float)Math.PI)) - 90.0F;

        this.setYRot(yaw);
        this.setYHeadRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
        this.yRotO = yaw;
        this.yBodyRotO = yaw;

        if (this.tickCount == 1) {
            this.level().playSound(null, this.blockPosition(), ModSounds.BOBICK_SPAWN.get(), SoundSource.MASTER, 2.0F, 1.0F);
        }

        double dist = this.distanceTo(sp);

        blockPlaceTimer++;
        if (blockPlaceTimer >= 2) {
            blockPlaceTimer = 0;
            BlockPos under = this.blockPosition().below();
            for (int bx = -2; bx <= 2; bx++) {
                for (int bz = -2; bz <= 2; bz++) {
                    BlockPos target = under.offset(bx, 0, bz);
                    if (this.level().getBlockState(target).is(Blocks.WATER)) {
                        this.level().setBlockAndUpdate(target, ModBlocks.CORRUPTION.get().defaultBlockState());
                    }
                }
            }
            if (this.isInWater()) {
                this.setDeltaMovement(this.getDeltaMovement().x, 0.1, this.getDeltaMovement().z);
            }
        }

        if (!isChasing) {
            if (dist <= 10.0D) {
                startChase(sp);
            }
        } else {
            chaseTimer++;

            if (chaseTimer >= 1200) {
                sp.connection.disconnect(Component.literal("§cYou have still some time. . ."));
                this.discard();
                return;
            }

            if (chaseTimer <= 60) {
                this.getNavigation().stop();
                this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
                this.xxa = 0; this.zza = 0; this.setSpeed(0);

                if (!hasPlayedCrunchSound) {
                    sp.playNotifySound(ModSounds.INTEGRITY_CRUNCH.get(), SoundSource.MASTER, 2.0F, 1.0F);
                    hasPlayedCrunchSound = true;
                }
            } else {
                if (this.horizontalCollision) {
                    BlockPos frontPos = this.blockPosition().relative(this.getDirection(), 1);
                    for (int y = 0; y < 3; y++) {
                        BlockPos target = frontPos.above(y);
                        BlockState state = this.level().getBlockState(target);
                        if (!state.isAir() && state.getDestroySpeed(this.level(), target) >= 0) {
                            this.level().destroyBlock(target, false);
                        }
                    }
                }

                this.getNavigation().moveTo(sp, 1.2D);

                if (!hasPlayedChaseSound) {
                    this.setState(2);
                    sp.playNotifySound(ModSounds.INTEGRITY_CHASE.get(), SoundSource.MASTER, 3.0F, 1.0F);
                    hasPlayedChaseSound = true;
                    soundTimer = 373;
                }

                if (soundTimer > 0) {
                    soundTimer--;
                    if (soundTimer == 0) {
                        sp.playNotifySound(ModSounds.INTEGRITY_CHASE.get(), SoundSource.MASTER, 3.0F, 1.0F);
                        soundTimer = 373;
                    }
                }
            }

            if (dist <= 3.0D && !this.caughtPlayers.contains(sp.getUUID())) {
                this.caughtPlayers.add(sp.getUUID());
                executeJumpscare(sp);
            }
        }
    }

    private void rollDice(ServerPlayer player) {
        int roll = this.random.nextInt(4);
        switch (roll) {
            case 0 -> this.discard();
            case 1 -> { spawnFloatingBedrock(); this.discard(); }
            case 2 -> {
                spawnFloatingBedrock();
                player.teleportTo(this.getX(), this.getY(), this.getZ());
                this.discard();
            }
            case 3 -> startChase(player);
        }
    }

    private void startChase(ServerPlayer player) {
        if (this.isChasing) return;
        this.isChasing = true;
        this.setState(1);
        this.chaseTimer = 0;
        this.hasPlayedChaseSound = false;
        this.hasPlayedCrunchSound = false;
    }

    private void spawnFloatingBedrock() {
        BlockPos center = this.blockPosition();
        for (int x = -2; x <= 2; x++) {
            for (int y = -2; y <= 2; y++) {
                for (int z = -2; z <= 2; z++) {
                    if (this.random.nextInt(3) == 0) {
                        BlockPos pos = center.offset(x, y, z);
                        if (this.level().getBlockState(pos).isAir()) {
                            this.level().setBlockAndUpdate(pos, Blocks.BEDROCK.defaultBlockState());
                        }
                    }
                }
            }
        }
    }

    private void executeJumpscare(ServerPlayer player) {
        player.hurt(player.damageSources().mobAttack(this), Float.MAX_VALUE);

        PacketDistributor.sendToPlayer(player, new BobickCrashPayload(
                "FATAL ERROR", "INTEGRITY HAS FOUND YOU.", "textures/gui/lwjgl_icon.png", "sounds/boss_scream.wav",
                50, true, 2000, true, true
        ));

        if (player.getServer() != null) {
            player.getServer().tell(new TickTask(player.getServer().getTickCount() + 100, () -> {
                BanUtil.permanentlyBan(player, "§4Integrity has found you.");
                if (player.getServer().getPlayerList().getPlayer(player.getUUID()) != null) {
                    player.connection.disconnect(Component.literal("INTEGRITY HAS FOUND YOU."));
                }
            }));
        }

        this.discard();
    }
}