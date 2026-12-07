package com.praporvito.thebrokenscriptremaked.entity;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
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
import net.minecraft.resources.ResourceLocation;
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

public class DisruptEntity extends PathfinderMob implements GeoEntity, ITbsLookable {

    public static final int STATE_CRAWL = 0; // Поведение в лабиринте (nbt_maze)
    public static final int STATE_STALK = 1; // Стоит и следит за игроком
    public static final int STATE_HELLO = 2; // Стоит и машет рукой (hello)
    public static final int STATE_ANGRY = 3; // Анимация angry (2 сек = 40 тиков), стопорит игрока
    public static final int STATE_CHASE = 4; // Погоня 1 минуту (1200 тиков)

    private static final EntityDataAccessor<Integer> AI_STATE =
            SynchedEntityData.defineId(DisruptEntity.class, EntityDataSerializers.INT);

    private static final ResourceLocation MAZE_DIM =
            ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "nbt_maze");

    private static final EntityDimensions CRAWL_DIMENSIONS = EntityDimensions.scalable(0.8F, 0.9F);
    private static final EntityDimensions STAND_DIMENSIONS = EntityDimensions.scalable(0.8F, 4.0F);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Set<UUID> caughtPlayers = new HashSet<>();

    private static final RawAnimation SCARY_CRAWL_WALK = RawAnimation.begin().thenLoop("scarycrawlwalk");
    private static final RawAnimation SCARY_CRAWL_IDLE = RawAnimation.begin().thenLoop("scarycrawlidle");
    private static final RawAnimation STALK_ANIM = RawAnimation.begin().thenLoop("stalk");
    private static final RawAnimation HELLO_ANIM = RawAnimation.begin().thenLoop("hello");
    private static final RawAnimation ANGRY_ANIM = RawAnimation.begin().thenPlayAndHold("angry");
    private static final RawAnimation CHASE_RUN = RawAnimation.begin().thenLoop("chaserun");
    private static final RawAnimation CHASE_IDLE = RawAnimation.begin().thenLoop("chaseidle");

    private int stateTimer = 0;
    private boolean helloMessageSent = false;
    private boolean fromHello = false;
    private int chaseSoundTimer = 0;

    public DisruptEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        this.setPersistenceRequired();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(AI_STATE, STATE_STALK);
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
        return getAiState() == STATE_CRAWL ? CRAWL_DIMENSIONS : STAND_DIMENSIONS;
    }

    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                DisruptEntity.this.setYBodyRot(DisruptEntity.this.getYHeadRot());
                DisruptEntity.this.yBodyRotO = DisruptEntity.this.getYHeadRot();
            }
        };
    }

    public int getAiState() {
        return this.entityData.get(AI_STATE);
    }

    public boolean isChasing() {
        return getAiState() == STATE_CHASE;
    }

    public void setAiState(int state) {
        this.entityData.set(AI_STATE, state);
        this.stateTimer = 0;
        this.refreshDimensions();
    }

    public void setHelloMode(boolean hello) {
        setAiState(hello ? STATE_HELLO : STATE_STALK);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 80.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24F)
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
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!this.level().isClientSide) {
            if (this.level().dimension().location().equals(MAZE_DIM)) {
                setAiState(STATE_CRAWL);
            } else if (getAiState() == STATE_CRAWL) {
                setAiState(this.random.nextFloat() < 0.35F ? STATE_HELLO : STATE_STALK);
            }
        }
    }

    @Override
    public void onPlayerLookedAt(Player player, boolean isDirectLook) {
        if (this.level().isClientSide) return;

        int state = getAiState();
        if (state == STATE_STALK && isDirectLook) {
            this.fromHello = false;
            setAiState(STATE_ANGRY);
        } else if (state == STATE_HELLO && !helloMessageSent) {
            sendHelloMessages(player);
        }
    }

    private void sendHelloMessages(Player player) {
        this.helloMessageSent = true;
        player.sendSystemMessage(Component.literal("D%sr#p? h%ll?"));
        player.sendSystemMessage(Component.literal("D%sr#p? i# fr#en&&-&&"));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;

        Player nearest = this.level().getNearestPlayer(this, 128.0);
        if (nearest == null || !nearest.isAlive()) {
            if (getAiState() != STATE_CRAWL && this.tickCount > 2400) {
                this.discard();
            }
            return;
        }

        int state = getAiState();
        stateTimer++;

        switch (state) {
            case STATE_CRAWL -> tickMazeCrawl(nearest);
            case STATE_STALK -> tickStalk(nearest);
            case STATE_HELLO -> tickHello(nearest);
            case STATE_ANGRY -> tickAngry(nearest);
            case STATE_CHASE -> tickChase(nearest);
        }
    }

    private void tickMazeCrawl(Player nearest) {
        this.setTarget(nearest);
        this.getLookControl().setLookAt(nearest, 30.0F, 30.0F);
        if (this.hasLineOfSight(nearest)) {
            this.getNavigation().stop();
            this.getMoveControl().setWantedPosition(nearest.getX(), nearest.getY(), nearest.getZ(), 1.0D);
        } else {
            Path currentPath = this.getNavigation().getPath();
            if (currentPath == null || currentPath.isDone() || this.tickCount % 20 == 0) {
                this.getNavigation().moveTo(nearest, 1.0D);
            }
        }
        if (this.distanceToSqr(nearest) <= 2.25D && this.tickCount % 20 == 0) {
            this.doHurtTarget(nearest);
        }
    }

    private void tickStalk(Player nearest) {
        this.getNavigation().stop();
        EntityVisionUtil.faceTarget(this, nearest);

        if (this.distanceToSqr(nearest) <= 100.0D || EntityVisionUtil.isPlayerLookingAt(nearest, this, 48.0D)) {
            this.fromHello = false;
            setAiState(STATE_ANGRY);
        }
    }

    private void tickHello(Player nearest) {
        this.getNavigation().stop();
        EntityVisionUtil.faceTarget(this, nearest);

        // Подошёл ближе 5 блоков (5^2 = 25) -> сразу chase + КРАШ при поимке
        if (this.distanceToSqr(nearest) < 25.0D) {
            this.fromHello = true;
            startChaseImmediately();
            return;
        }

        if (!helloMessageSent && EntityVisionUtil.isPlayerLookingAt(nearest, this, 64.0D)) {
            sendHelloMessages(nearest);
        }

        if (helloMessageSent && stateTimer > 400 && !EntityVisionUtil.isPlayerLookingAt(nearest, this, 64.0D)) {
            this.discard();
        }
    }

    private void tickAngry(Player nearest) {
        this.getNavigation().stop();
        EntityVisionUtil.faceTarget(this, nearest);

        if (nearest instanceof ServerPlayer serverPlayer && !serverPlayer.isCreative() && !serverPlayer.isSpectator()) {
            serverPlayer.setDeltaMovement(0.0D, Math.min(0.0D, serverPlayer.getDeltaMovement().y), 0.0D);
            serverPlayer.hurtMarked = true;
            serverPlayer.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 10, false, false, false));
            forcePlayerLookAt(serverPlayer);
        }

        if (stateTimer >= 40) {
            startChaseImmediately();
        }
    }

    private void startChaseImmediately() {
        AttributeInstance speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.setBaseValue(0.46D);
        }
        setAiState(STATE_CHASE);
        this.chaseSoundTimer = 0;
    }

    private void tickChase(Player nearest) {
        if (chaseSoundTimer <= 0) {
            this.level().playSound(
                    null,
                    this.blockPosition(),
                    ModSounds.DISTURB_CHASE.get(),
                    SoundSource.HOSTILE,
                    2.5F,
                    1.0F
            );
            chaseSoundTimer = 300;
        }
        chaseSoundTimer--;

        this.setTarget(nearest);
        this.getLookControl().setLookAt(nearest, 90.0F, 90.0F);

        if (this.horizontalCollision && this.tickCount % 5 == 0) {
            breakBlocksTowards(nearest);
        }

        if (this.hasLineOfSight(nearest)) {
            this.getNavigation().stop();
            this.getMoveControl().setWantedPosition(nearest.getX(), nearest.getY(), nearest.getZ(), 1.15D);
        } else {
            Path currentPath = this.getNavigation().getPath();
            if (currentPath == null || currentPath.isDone() || this.tickCount % 15 == 0) {
                boolean moved = this.getNavigation().moveTo(nearest, 1.15D);
                if (!moved) {
                    handleUnreachableTarget(nearest);
                }
            }
        }

        if (this.distanceToSqr(nearest) <= 3.0D) {
            if (nearest instanceof ServerPlayer sp && !this.caughtPlayers.contains(sp.getUUID())) {
                this.caughtPlayers.add(sp.getUUID());
                killAndKick(sp);
            }
            return;
        }

        if (stateTimer >= 1200) {
            this.discard();
        }
    }

    private void killAndKick(ServerPlayer player) {
        if (this.fromHello) {
            // При hello-версии: шот + фейковый краш + кик
            player.hurt(player.damageSources().mobAttack(this), Float.MAX_VALUE);

            PacketDistributor.sendToPlayer(player, new BobickCrashPayload(
                    "FATAL ERROR",
                    "D%sr#p? i# n%t fr#en&&-&&\nNO WAY OUT",
                    "textures/gui/lwjgl_icon.png",
                    "sounds/jumpscare.wav",
                    25,
                    true,
                    2000,
                    true,
                    true
            ));

            if (player.getServer() != null) {
                player.getServer().tell(new TickTask(player.getServer().getTickCount() + 60, () -> {
                    if (player.getServer().getPlayerList().getPlayer(player.getUUID()) != null) {
                        player.connection.disconnect(Component.literal("§cD%sr#p? i# n%t fr#en&&-&&\n§4NO WAY OUT"));
                    }
                }));
            }
        } else {
            // При обычной погоне (из stalk): без краша, сразу шот + кик с сообщением
            player.setHealth(0.0F);
            player.connection.disconnect(Component.literal("§cD%sr#p? i# n%t fr#en&&-&&\n§4NO WAY OUT"));
        }

        this.discard();
    }

    private void handleUnreachableTarget(Player target) {
        ReachabilityUtil.Result res = ReachabilityUtil.evaluate(
                this.level(), this.blockPosition(), target.blockPosition(), 4, 3, 3
        );
        if (res == ReachabilityUtil.Result.BREAK) {
            breakBlocksTowards(target);
        } else if (res == ReachabilityUtil.Result.NONE && this.tickCount % 40 == 0) {
            BlockPos spot = ReachabilityUtil.findTeleportSpot(
                    this.level(), target.blockPosition(), target.getYRot(), 4, 3, 3
            );
            if (spot != null) {
                this.teleportTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D);
            }
        }
    }

    private void breakBlocksTowards(Player target) {
        int stepX = (int) Math.signum(target.getX() - this.getX());
        int stepZ = (int) Math.signum(target.getZ() - this.getZ());
        BlockPos base = this.blockPosition();
        int dy = target.blockPosition().getY() - base.getY();

        if (dy > 1) {
            destroyBreakable(base.above(4));
            destroyBreakable(base.above(5));
        }

        if (stepX == 0 && stepZ == 0) return;

        int minY = dy >= 1 ? 1 : 0;
        for (int y = minY; y < 4; y++) {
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

        player.teleportTo(
                player.serverLevel(),
                player.getX(),
                player.getY(),
                player.getZ(),
                targetYaw,
                Mth.clamp(targetPitch, -90.0F, 90.0F)
        );
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("DisruptState", getAiState());
        tag.putInt("StateTimer", stateTimer);
        tag.putBoolean("HelloSent", helloMessageSent);
        tag.putBoolean("FromHello", fromHello);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("DisruptState")) {
            setAiState(tag.getInt("DisruptState"));
        }
        this.stateTimer = tag.getInt("StateTimer");
        this.helloMessageSent = tag.getBoolean("HelloSent");
        this.fromHello = tag.getBoolean("FromHello");
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main_controller", 3, state -> {
            int aiState = getAiState();
            return switch (aiState) {
                case STATE_STALK -> state.setAndContinue(STALK_ANIM);
                case STATE_HELLO -> state.setAndContinue(HELLO_ANIM);
                case STATE_ANGRY -> state.setAndContinue(ANGRY_ANIM);
                case STATE_CHASE -> state.setAndContinue(state.isMoving() ? CHASE_RUN : CHASE_IDLE);
                default -> state.setAndContinue(
                        (this.getTarget() != null || state.isMoving()) ? SCARY_CRAWL_WALK : SCARY_CRAWL_IDLE
                );
            };
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}