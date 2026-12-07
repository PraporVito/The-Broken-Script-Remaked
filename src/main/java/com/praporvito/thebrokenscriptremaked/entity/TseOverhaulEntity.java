package com.praporvito.thebrokenscriptremaked.entity;

import com.praporvito.thebrokenscriptremaked.client.HorrorMusicSystem;
import com.praporvito.thebrokenscriptremaked.network.BobickCrashPayload;
import com.praporvito.thebrokenscriptremaked.sound.ModSounds;
import com.praporvito.thebrokenscriptremaked.util.BanUtil;
import com.praporvito.thebrokenscriptremaked.util.EntityVisionUtil;
import com.praporvito.thebrokenscriptremaked.world.MoonPhaseManager;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Random;

public class TseOverhaulEntity extends PathfinderMob implements GeoEntity, ITbsLookable {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private static final Random RANDOM = new Random();

    public static final int STATE_STALK = 0;
    public static final int STATE_ANGRY = 1;
    public static final int STATE_CHASE = 2;

    private static final EntityDataAccessor<Integer> DATA_STATE =
            SynchedEntityData.defineId(TseOverhaulEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_HAS_SPAWNED =
            SynchedEntityData.defineId(TseOverhaulEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_SPAWN_TICKS =
            SynchedEntityData.defineId(TseOverhaulEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_IS_NIGHTMARE =
            SynchedEntityData.defineId(TseOverhaulEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_IS_CRAWLING =
            SynchedEntityData.defineId(TseOverhaulEntity.class, EntityDataSerializers.BOOLEAN);

    private static final int SPAWN_DURATION       = 720;
    private static final int ANGRY_DURATION       = 120;
    private static final int ANGRY_SOUND_CHASE    = 110;
    private static final int ANGRY_SOUND_END_NEAR = 90;
    private static final int CHASE_DURATION       = 1000;
    private static final int JUMP_COOLDOWN        = 40;
    private static final double WALK_SPEED        = 0.15D;
    private static final double CHASE_SPEED       = 0.6D;

    private static final RawAnimation SPAWN = RawAnimation.begin().thenPlay("spawn");
    private static final RawAnimation ANGRY = RawAnimation.begin().thenPlay("angry");
    private static final RawAnimation CHASE = RawAnimation.begin().thenLoop("chase");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation WALK_RED = RawAnimation.begin().thenLoop("walk_redeyes");
    private static final RawAnimation SCARY_STALK_RED = RawAnimation.begin().thenLoop("scarystalk_redeyes");
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");

    private boolean hasBeenSeen = false;
    private boolean angryEndNearPlayed = false;
    private boolean angryChaseSoundPlayed = false;
    private boolean chaseMusicPlaying = false;
    private boolean clientMusicTriggered = false;
    private boolean hasCaughtPlayer = false;
    private int angryTicks = 0;
    private int chaseTicks = 0;
    private int jumpCooldown = 0;
    private int lastLookedAtTick = -100;

    public TseOverhaulEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 500.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.9D)
                .add(Attributes.FOLLOW_RANGE, 256.0D)
                .add(Attributes.ATTACK_DAMAGE, 20.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.STEP_HEIGHT, 8.0F);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STATE, STATE_STALK);
        builder.define(DATA_HAS_SPAWNED, false);
        builder.define(DATA_SPAWN_TICKS, 0);
        builder.define(DATA_IS_NIGHTMARE, false);
        builder.define(DATA_IS_CRAWLING, false);
    }

    public int getState() { return this.entityData.get(DATA_STATE); }
    public void setState(int state) { this.entityData.set(DATA_STATE, state); }
    public boolean getHasSpawned() { return this.entityData.get(DATA_HAS_SPAWNED); }
    public void setHasSpawned(boolean v) { this.entityData.set(DATA_HAS_SPAWNED, v); }
    public int getSpawnTicks() { return this.entityData.get(DATA_SPAWN_TICKS); }
    public void setSpawnTicks(int v) { this.entityData.set(DATA_SPAWN_TICKS, v); }
    public boolean getIsNightmare() { return this.entityData.get(DATA_IS_NIGHTMARE); }
    public void setIsNightmare(boolean v) { this.entityData.set(DATA_IS_NIGHTMARE, v); }
    public boolean getIsCrawling() { return this.entityData.get(DATA_IS_CRAWLING); }
    public void setIsCrawling(boolean v) { this.entityData.set(DATA_IS_CRAWLING, v); }

    @Override
    public void onPlayerLookedAt(Player player, boolean isDirectLook) {
        if (this.level().isClientSide) return;
        this.lastLookedAtTick = this.tickCount;

        if (isDirectLook && !this.hasBeenSeen && getState() == STATE_STALK && this.distanceTo(player) <= 128.0D) {
            this.hasBeenSeen = true;
            setIsCrawling(false);
            this.getNavigation().stop();
            this.setDeltaMovement(0, this.getDeltaMovement().y, 0);

            if (RANDOM.nextFloat() < 0.25F) {
                this.discard();
                return;
            }

            if (getIsNightmare()) {
                setState(STATE_CHASE);
                this.chaseTicks = 0;
                this.chaseMusicPlaying = true;
                if (this.level() instanceof ServerLevel sl) {
                    playToNearby(sl, ModSounds.TSE_CHASE.get(), 4.0F);
                    playToNearby(sl, ModSounds.THE_END_IS_NEAR.get(), 4.0F);
                }
            } else {
                setState(STATE_ANGRY);
                this.angryTicks = 0;
                this.angryEndNearPlayed = false;
                this.angryChaseSoundPlayed = false;
            }
        }
    }
    @Override
    public void tick() {
        super.tick();

        if (this.level().isClientSide) {
            if (!getHasSpawned() && !this.clientMusicTriggered && getSpawnTicks() <= 5) {
                this.clientMusicTriggered = true;
                HorrorMusicSystem.triggerSpawnMusic();
            }
            return;
        }

        if (jumpCooldown > 0) jumpCooldown--;

        if (this.tickCount == 1 && !getHasSpawned()) {
            long day = this.level().getDayTime() / 24000L;
            boolean nightmare = MoonPhaseManager.isEternalNight(day) || MoonPhaseManager.getCustomMoonPhase(day) == 7;
            setIsNightmare(nightmare);

            if (this.level() instanceof ServerLevel sl) {
                playToNearby(sl, ModSounds.TSE_SPAWN.get(), 3.0F);
            }
        }

        if (!getHasSpawned()) {
            this.getNavigation().stop();
            this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
            setSpawnTicks(getSpawnTicks() + 1);
            if (getSpawnTicks() >= SPAWN_DURATION) setHasSpawned(true);
            return;
        }

        Player player = this.level().getNearestPlayer(this, 256.0D);
        if (player == null) return;

        EntityVisionUtil.faceTarget(this, player);
        double dist = this.distanceTo(player);
        int state = getState();

        if (state == STATE_STALK) {
            if (!hasBeenSeen) {
                boolean inFov = (this.tickCount - this.lastLookedAtTick) < 5;
                if (inFov) {
                    setIsCrawling(false);
                    this.getNavigation().stop();
                    this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
                } else {
                    boolean isNightTime = this.level().isNight() || MoonPhaseManager.isEternalNight(this.level().getDayTime() / 24000L);
                    boolean shouldSneak = getIsNightmare() || isNightTime;

                    if (shouldSneak && dist > 4.0D) {
                        setIsCrawling(true);
                        this.getNavigation().moveTo(player, WALK_SPEED);
                    } else {
                        setIsCrawling(false);
                        this.getNavigation().stop();
                        this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
                    }
                }
            }
        } else if (state == STATE_ANGRY) {
            this.getNavigation().stop();
            this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
            this.angryTicks++;

            if (this.angryTicks == ANGRY_SOUND_CHASE && !angryChaseSoundPlayed) {
                angryChaseSoundPlayed = true;
                if (this.level() instanceof ServerLevel sl) playToNearby(sl, ModSounds.TSE_CHASE.get(), 4.0F);
            }
            if (this.angryTicks == ANGRY_SOUND_END_NEAR && !angryEndNearPlayed) {
                angryEndNearPlayed = true;
                if (this.level() instanceof ServerLevel sl) playToNearby(sl, ModSounds.THE_END_IS_NEAR.get(), 4.0F);
            }

            if (this.angryTicks >= ANGRY_DURATION) {
                setState(STATE_CHASE);
                this.chaseTicks = 0;
                this.chaseMusicPlaying = true;
            }
        } else if (state == STATE_CHASE) {
            chaseTicks++;

            if (!chaseMusicPlaying) {
                if (this.level() instanceof ServerLevel sl) playToNearby(sl, ModSounds.TSE_CHASE.get(), 4.0F);
                chaseMusicPlaying = true;
            }

            if (chaseTicks >= CHASE_DURATION) {
                this.discard();
                return;
            }

            Vec3 horizontal = new Vec3(player.getX() - this.getX(), 0, player.getZ() - this.getZ());
            if (horizontal.lengthSqr() > 1.0E-4) {
                horizontal = horizontal.normalize();
                Vec3 mv = this.getDeltaMovement();
                this.setDeltaMovement(horizontal.x * CHASE_SPEED, mv.y, horizontal.z * CHASE_SPEED);
            }

            if (!this.hasCaughtPlayer && player instanceof ServerPlayer sp
                    && this.getBoundingBox().inflate(0.6D).intersects(player.getBoundingBox())) {
                this.hasCaughtPlayer = true;
                executeJumpscareAndBan(sp);
                return;
            }

            if (this.horizontalCollision) {
                BlockPos frontPos = this.blockPosition().relative(this.getDirection(), 1);
                for (int y = 0; y < 8; y++) {
                    BlockPos target = frontPos.above(y);
                    BlockState bstate = this.level().getBlockState(target);
                    if (!bstate.isAir() && !bstate.is(Blocks.BEDROCK) && !bstate.is(Blocks.BARRIER)
                            && bstate.getDestroySpeed(this.level(), target) >= 0) {
                        this.level().destroyBlock(target, false);
                    }
                }
                if (jumpCooldown == 0 && this.onGround()) {
                    Vec3 mv = this.getDeltaMovement();
                    this.setDeltaMovement(mv.x, 0.65D, mv.z);
                    jumpCooldown = JUMP_COOLDOWN;
                }
            }
        }
    }

    private void executeJumpscareAndBan(ServerPlayer player) {
        stopChaseMusic();
        this.chaseMusicPlaying = false;
        player.hurt(player.damageSources().mobAttack(this), Float.MAX_VALUE);

        PacketDistributor.sendToPlayer(player, new BobickCrashPayload(
                "FATAL ERROR",
                "THE END IS NEAR.",
                "textures/gui/lwjgl_icon.png",
                "sounds/boss_scream.wav",
                50, true, 2000, true, true
        ));

        if (player.getServer() != null) {
            player.getServer().tell(new TickTask(player.getServer().getTickCount() + 100, () -> {
                BanUtil.permanentlyBan(player, "§4The end is near.");
                if (player.getServer().getPlayerList().getPlayer(player.getUUID()) != null) {
                    player.connection.disconnect(Component.literal("The end is near."));
                }
            }));
        }

        this.discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!this.level().isClientSide && this.chaseMusicPlaying) {
            stopChaseMusic();
            this.chaseMusicPlaying = false;
        }
        super.remove(reason);
    }

    private void stopChaseMusic() {
        if (!(this.level() instanceof ServerLevel sl)) return;
        ClientboundStopSoundPacket stopChase = new ClientboundStopSoundPacket(
                ModSounds.TSE_CHASE.get().getLocation(), SoundSource.MASTER);
        ClientboundStopSoundPacket stopEndNear = new ClientboundStopSoundPacket(
                ModSounds.THE_END_IS_NEAR.get().getLocation(), SoundSource.MASTER);
        for (ServerPlayer sp : sl.players()) {
            if (sp.distanceTo(this) <= 256.0D) {
                sp.connection.send(stopChase);
                sp.connection.send(stopEndNear);
            }
        }
    }

    private void playToNearby(ServerLevel level, SoundEvent sound, float volume) {
        for (ServerPlayer sp : level.players()) {
            if (sp.distanceTo(this) <= 256.0D) sp.playNotifySound(sound, SoundSource.MASTER, volume, 1.0F);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("State", getState());
        tag.putBoolean("HasBeenSeen", this.hasBeenSeen);
        tag.putBoolean("HasSpawned", getHasSpawned());
        tag.putInt("SpawnTicks", getSpawnTicks());
        tag.putInt("AngryTicks", this.angryTicks);
        tag.putInt("ChaseTicks", this.chaseTicks);
        tag.putBoolean("AngryEndNearPlayed", this.angryEndNearPlayed);
        tag.putBoolean("AngryChaseSoundPlayed", this.angryChaseSoundPlayed);
        tag.putBoolean("IsNightmare", getIsNightmare());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setState(tag.getInt("State"));
        this.hasBeenSeen = tag.getBoolean("HasBeenSeen");
        setHasSpawned(tag.getBoolean("HasSpawned"));
        setSpawnTicks(tag.getInt("SpawnTicks"));
        this.angryTicks = tag.getInt("AngryTicks");
        this.chaseTicks = tag.getInt("ChaseTicks");
        this.angryEndNearPlayed = tag.getBoolean("AngryEndNearPlayed");
        this.angryChaseSoundPlayed = tag.getBoolean("AngryChaseSoundPlayed");
        setIsNightmare(tag.getBoolean("IsNightmare"));

        if (!getHasSpawned() && getSpawnTicks() > 0) setHasSpawned(true);
        if (getState() == STATE_CHASE) this.chaseMusicPlaying = false;
        if (getState() == STATE_STALK) this.hasBeenSeen = false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "behavior", 0, state -> {
            if (!this.getHasSpawned()) return state.setAndContinue(SPAWN);

            return switch (getState()) {
                case STATE_ANGRY -> state.setAndContinue(ANGRY);
                case STATE_CHASE -> state.setAndContinue(CHASE);
                default -> {
                    if (this.getIsCrawling()) yield state.setAndContinue(this.getIsNightmare() ? WALK_RED : WALK);
                    if (this.getIsNightmare()) yield state.setAndContinue(SCARY_STALK_RED);
                    yield state.setAndContinue(IDLE);
                }
            };
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
