package com.praporvito.thebrokenscriptremaked.entity;

import com.praporvito.thebrokenscriptremaked.network.BobickCrashPayload;
import com.praporvito.thebrokenscriptremaked.sound.ModSounds;
import com.praporvito.thebrokenscriptremaked.util.EntityVisionUtil;
import com.praporvito.thebrokenscriptremaked.util.ReachabilityUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.pathfinder.Path;
import net.neoforged.neoforge.network.PacketDistributor;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class CircuitEntity extends PathfinderMob implements GeoEntity, ITbsLookable {

    public static final int STATE_IDLE = 0;       // Стоит в idle и смотрит на игрока
    public static final int STATE_ANGRY = 1;      // Анимация angry (2 сек = 40 тиков), стопорит игрока
    public static final int STATE_CHASE = 2;      // Обычная погоня (chaserun / chaseidle)
    public static final int STATE_CAVE_IDLE = 3;  // Шахтный режим: ждёт попадания в FOV (caveidle)
    public static final int STATE_CAVE_CHASE = 4; // Шахтный режим: сразу бежит в caverun

    private static final EntityDataAccessor<Integer> AI_STATE =
            SynchedEntityData.defineId(CircuitEntity.class, EntityDataSerializers.INT);

    private static final EntityDimensions STAND_DIMENSIONS = EntityDimensions.scalable(0.9F, 5.5F);
    private static final EntityDimensions CAVE_DIMENSIONS = EntityDimensions.scalable(0.9F, 1.8F);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Set<UUID> caughtPlayers = new HashSet<>();

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ANGRY_ANIM = RawAnimation.begin().thenPlayAndHold("angry");
    private static final RawAnimation CHASE_RUN = RawAnimation.begin().thenLoop("chaserun");
    private static final RawAnimation CHASE_IDLE = RawAnimation.begin().thenLoop("chaseidle");
    private static final RawAnimation CAVE_IDLE = RawAnimation.begin().thenLoop("caveidle");
    private static final RawAnimation CAVE_RUN = RawAnimation.begin().thenLoop("caverun");

    private int stateTimer = 0;
    private int chaseSoundTimer = 0;

    public CircuitEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        this.setPersistenceRequired();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(AI_STATE, STATE_IDLE);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (AI_STATE.equals(key)) {
            this.refreshDimensions();
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        int s = getAiState();
        return (s == STATE_CAVE_IDLE || s == STATE_CAVE_CHASE) ? CAVE_DIMENSIONS : STAND_DIMENSIONS;
    }

    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                CircuitEntity.this.setYBodyRot(CircuitEntity.this.getYHeadRot());
                CircuitEntity.this.yBodyRotO = CircuitEntity.this.getYHeadRot();
            }
        };
    }

    public int getAiState() {
        return this.entityData.get(AI_STATE);
    }

    public void setAiState(int state) {
        this.entityData.set(AI_STATE, state);
        this.stateTimer = 0;
        this.refreshDimensions();
    }

    public boolean isChasing() {
        int s = getAiState();
        return s == STATE_CHASE || s == STATE_CAVE_CHASE;
    }

    /**
     * Запускает мгновенную погоню (например, когда вылез из заражённого моба-скинвалкера)
     */
    public void startImmediateChase() {
        AttributeInstance speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.setBaseValue(0.48D);
        }
        setAiState(STATE_CHASE);
        this.chaseSoundTimer = 0;
    }

    /**
     * Переводит в шахтный режим (сидит в caveidle и при попадании в FOV сразу бежит)
     */
    public void setCaveMode() {
        setAiState(STATE_CAVE_IDLE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 100.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25F)
                .add(Attributes.FOLLOW_RANGE, 128.0)
                .add(Attributes.STEP_HEIGHT, 3.0)
                .add(Attributes.ATTACK_DAMAGE, 1000.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void onPlayerLookedAt(Player player, boolean isDirectLook) {
        if (this.level().isClientSide) return;

        int state = getAiState();
        if (state == STATE_IDLE && isDirectLook) {
            // Как у Disrupt: стопорит игрока и врубает angry
            setAiState(STATE_ANGRY);
        } else if (state == STATE_CAVE_IDLE) {
            // В шахте при попадании в FOV сразу бежит без angry
            startCaveChase();
        }
    }

    private void startCaveChase() {
        AttributeInstance speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.setBaseValue(0.50D);
        }
        setAiState(STATE_CAVE_CHASE);
        this.chaseSoundTimer = 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;

        Player nearest = this.level().getNearestPlayer(this, 128.0);
        if (nearest == null || !nearest.isAlive()) {
            if (this.tickCount > 2400) {
                this.discard();
            }
            return;
        }

        int state = getAiState();
        stateTimer++;

        switch (state) {
            case STATE_IDLE -> tickIdle(nearest);
            case STATE_ANGRY -> tickAngry(nearest);
            case STATE_CAVE_IDLE -> tickCaveIdle(nearest);
            case STATE_CHASE, STATE_CAVE_CHASE -> tickChase(nearest, state == STATE_CAVE_CHASE);
        }
    }

    private void tickIdle(Player nearest) {
        this.getNavigation().stop();
        EntityVisionUtil.faceTarget(this, nearest);

        if (this.distanceToSqr(nearest) <= 100.0D || EntityVisionUtil.isPlayerLookingAt(nearest, this, 48.0D)) {
            setAiState(STATE_ANGRY);
        }
    }

    private void tickCaveIdle(Player nearest) {
        this.getNavigation().stop();
        EntityVisionUtil.faceTarget(this, nearest);

        if (this.distanceToSqr(nearest) <= 64.0D || EntityVisionUtil.isPlayerLookingAt(nearest, this, 48.0D)) {
            startCaveChase();
        }
    }
    private void tickAngry(Player nearest) {
        this.getNavigation().stop();
        EntityVisionUtil.faceTarget(this, nearest);

        if (nearest instanceof ServerPlayer serverPlayer && !serverPlayer.isSpectator()) {
            // Стопорим движение (в выживании/приключении)
            if (!serverPlayer.isCreative()) {
                serverPlayer.setDeltaMovement(0.0D, Math.min(0.0D, serverPlayer.getDeltaMovement().y), 0.0D);
                serverPlayer.hurtMarked = true;
                serverPlayer.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 10, false, false, false));
            }
            // Жёстко фиксируем взгляд игрока на Circuit каждый тик
            forcePlayerLookAt(serverPlayer);
        }

        // Длина анимации angry = 2 секунды (40 тиков)
        if (stateTimer >= 40) {
            startImmediateChase();
        }
    }

    private void tickChase(Player nearest, boolean isCave) {
        if (chaseSoundTimer <= 0) {
            this.level().playSound(
                    null,
                    this.blockPosition(),
                    ModSounds.DISTURB_CHASE.get(),
                    SoundSource.HOSTILE,
                    2.5F,
                    0.85F
            );
            chaseSoundTimer = 300;
        }
        chaseSoundTimer--;

        this.setTarget(nearest);
        this.getLookControl().setLookAt(nearest, 90.0F, 90.0F);

        int clearHeight = isCave ? 2 : 5;

        if (this.horizontalCollision && this.tickCount % 5 == 0) {
            breakBlocksTowards(nearest, clearHeight);
        }

        if (this.hasLineOfSight(nearest)) {
            this.getNavigation().stop();
            this.getMoveControl().setWantedPosition(nearest.getX(), nearest.getY(), nearest.getZ(), 1.2D);
        } else {
            Path currentPath = this.getNavigation().getPath();
            if (currentPath == null || currentPath.isDone() || this.tickCount % 15 == 0) {
                boolean moved = this.getNavigation().moveTo(nearest, 1.2D);
                if (!moved) {
                    handleUnreachableTarget(nearest, clearHeight);
                }
            }
        }

        if (this.distanceToSqr(nearest) <= 3.2D) {
            if (nearest instanceof ServerPlayer sp && !this.caughtPlayers.contains(sp.getUUID())) {
                this.caughtPlayers.add(sp.getUUID());
                killAndKick(sp);
            }
            return;
        }

        // Погоня длится 1 минуту (1200 тиков)
        if (stateTimer >= 1200) {
            this.discard();
        }
    }

    private void killAndKick(ServerPlayer player) {
        player.hurt(player.damageSources().mobAttack(this), Float.MAX_VALUE);

        PacketDistributor.sendToPlayer(player, new BobickCrashPayload(
                "FATAL ERROR",
                "CIRCUIT HAS ASSIMILATED YOU.\nTHERE IS NO ESCAPE.",
                "textures/gui/lwjgl_icon.png",
                "sounds/jumpscare.wav",
                30,
                true,
                2000,
                true,
                true
        ));

        if (player.getServer() != null) {
            player.getServer().tell(new TickTask(player.getServer().getTickCount() + 60, () -> {
                if (player.getServer().getPlayerList().getPlayer(player.getUUID()) != null) {
                    player.connection.disconnect(Component.literal("§cCIRCUIT HAS ASSIMILATED YOU."));
                }
            }));
        }

        this.discard();
    }

    private void handleUnreachableTarget(Player target, int height) {
        ReachabilityUtil.Result res = ReachabilityUtil.evaluate(
                this.level(), this.blockPosition(), target.blockPosition(), height, 3, 3
        );
        if (res == ReachabilityUtil.Result.BREAK) {
            breakBlocksTowards(target, height);
        } else if (res == ReachabilityUtil.Result.NONE && this.tickCount % 40 == 0) {
            BlockPos spot = ReachabilityUtil.findTeleportSpot(
                    this.level(), target.blockPosition(), target.getYRot(), height, 3, 3
            );
            if (spot != null) {
                this.teleportTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D);
            }
        }
    }

    private void breakBlocksTowards(Player target, int height) {
        int stepX = (int) Math.signum(target.getX() - this.getX());
        int stepZ = (int) Math.signum(target.getZ() - this.getZ());
        BlockPos base = this.blockPosition();
        int dy = target.blockPosition().getY() - base.getY();

        if (dy > 1) {
            destroyBreakable(base.above(height));
            destroyBreakable(base.above(height + 1));
        }

        if (stepX == 0 && stepZ == 0) return;

        int minY = dy >= 1 ? 1 : 0;
        for (int y = minY; y < height; y++) {
            destroyBreakable(base.offset(stepX, y, stepZ));
        }
    }

    private void destroyBreakable(BlockPos pos) {
        BlockState state = this.level().getBlockState(pos);
        if (state.isAir() || state.getDestroySpeed(this.level(), pos) < 0.0F) return;

        if (state.getBlock() instanceof DoorBlock) {
            DoubleBlockHalf half = state.getValue(DoorBlock.HALF);
            if (half == DoubleBlockHalf.LOWER) {
                this.level().destroyBlock(pos.above(), false);
            } else {
                this.level().destroyBlock(pos.below(), false);
            }
        }
        this.level().destroyBlock(pos, false);
    }

    private void forcePlayerLookAt(ServerPlayer player) {
        double dx = this.getX() - player.getX();
        double dy = (this.getY() + this.getEyeHeight() * 0.85D) - player.getEyeY();
        double dz = this.getZ() - player.getZ();

        double horizDist = Math.sqrt(dx * dx + dz * dz);
        float targetYaw = (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
        float targetPitch = (float) -(Mth.atan2(dy, horizDist) * (180.0D / Math.PI));
        targetPitch = Mth.clamp(targetPitch, -90.0F, 90.0F);

        player.setYRot(targetYaw);
        player.setXRot(targetPitch);
        player.setYHeadRot(targetYaw);
        player.connection.teleport(player.getX(), player.getY(), player.getZ(), targetYaw, targetPitch);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("CircuitState", getAiState());
        tag.putInt("StateTimer", stateTimer);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("CircuitState")) {
            setAiState(tag.getInt("CircuitState"));
        }
        this.stateTimer = tag.getInt("StateTimer");
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main_controller", 2, state -> {
            int aiState = getAiState();
            return switch (aiState) {
                case STATE_ANGRY -> state.setAndContinue(ANGRY_ANIM);
                case STATE_CHASE -> state.setAndContinue(state.isMoving() ? CHASE_RUN : CHASE_IDLE);
                case STATE_CAVE_IDLE -> state.setAndContinue(CAVE_IDLE);
                case STATE_CAVE_CHASE -> state.setAndContinue(state.isMoving() ? CAVE_RUN : CAVE_IDLE);
                default -> state.setAndContinue(IDLE_ANIM);
            };
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
