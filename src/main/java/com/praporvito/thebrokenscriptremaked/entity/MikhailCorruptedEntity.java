package com.praporvito.thebrokenscriptremaked.entity;

import com.praporvito.thebrokenscriptremaked.network.MikhailIntroPayload;
import com.praporvito.thebrokenscriptremaked.sound.ModSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Random;
import java.util.UUID;

/**
 * Corrupted Михаил. Появляется через 3 дня после повреждённого.
 * Стоит в ~40 блоках (stalk/help), при приближении запускает transform-интро,
 * затем angry, идёт к игроку и кикает его.
 */
public class MikhailCorruptedEntity extends PathfinderMob implements GeoEntity {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private static final Random RANDOM = new Random();

    public static final int STATE_IDLE = 0;
    public static final int STATE_INTRO = 1;
    public static final int STATE_ANGRY = 2;
    public static final int STATE_CHASE = 3;

    private static final int INTRO_DURATION = 120;
    private static final int ANGRY_DURATION = 100;
    private static final int CRUNCH_DELAY = 25;
    private static final double TRIGGER_DISTANCE = 20.0D;

    private static final EntityDataAccessor<Integer> DATA_STATE =
            SynchedEntityData.defineId(MikhailCorruptedEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_VARIANT =
            SynchedEntityData.defineId(MikhailCorruptedEntity.class, EntityDataSerializers.INT);

    private int stateTicks = 0;
    private int repathCooldown = 0;
    private UUID targetUuid = null;
    private boolean kicked = false;
    private boolean crunchPlayed = false;

    public MikhailCorruptedEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 500.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.35D)
                .add(Attributes.FOLLOW_RANGE, 128.0D)
                .add(Attributes.ATTACK_DAMAGE, 1000.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STATE, STATE_IDLE);
        builder.define(DATA_VARIANT, RANDOM.nextInt(2));
    }

    public int getState() { return this.entityData.get(DATA_STATE); }
    public void setState(int state) { this.entityData.set(DATA_STATE, state); }
    public int getVariant() { return this.entityData.get(DATA_VARIANT); }
    public void setVariant(int variant) { this.entityData.set(DATA_VARIANT, variant); }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;

        Player player = findTarget();
        if (player == null) return;

        switch (getState()) {
            case STATE_IDLE -> {
                face(player);
                this.getNavigation().stop();
                this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
                if (this.distanceTo(player) <= TRIGGER_DISTANCE) {
                    beginIntro(player);
                }
            }
            case STATE_INTRO -> {
                this.getNavigation().stop();
                this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
                freezeAndLook(player);
                this.stateTicks++;
                if (!this.crunchPlayed && this.stateTicks >= CRUNCH_DELAY) {
                    this.crunchPlayed = true;
                    if (player instanceof ServerPlayer sp) {
                        sp.playNotifySound(ModSounds.INTEGRITY_CRUNCH.get(), SoundSource.MASTER, 2.0F, 1.0F);
                    }
                }
                if (this.stateTicks >= INTRO_DURATION) {
                    this.stateTicks = 0;
                    setState(STATE_ANGRY);
                    if (player instanceof ServerPlayer sp) {
                        PacketDistributor.sendToPlayer(sp, new MikhailIntroPayload(this.getId()));
                    }
                }
            }
            case STATE_ANGRY -> {
                this.getNavigation().stop();
                this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
                forceLook(player);
                this.stateTicks++;
                if (this.stateTicks >= ANGRY_DURATION) {
                    this.stateTicks = 0;
                    this.repathCooldown = 0;
                    setState(STATE_CHASE);
                    if (player instanceof ServerPlayer sp) {
                        PacketDistributor.sendToPlayer(sp, new MikhailIntroPayload(this.getId()));
                    }
                }
            }
            case STATE_CHASE -> {
                forceLook(player);
                if (this.repathCooldown-- <= 0) {
                    this.getNavigation().moveTo(player, 1.0D);
                    this.repathCooldown = 10;
                }
                this.getLookControl().setLookAt(player, 30.0F, 30.0F);
                if (player instanceof ServerPlayer sp && !this.kicked
                        && this.getBoundingBox().inflate(0.5D).intersects(player.getBoundingBox())) {
                    this.kicked = true;
                    sp.connection.disconnect(Component.literal("ERR_ММихаилл - НЕЕЕЕЕЕЕЕ-Е-Е-ЕЕ"));
                    this.discard();
                }
            }
        }
    }

    private Player findTarget() {
        if (this.targetUuid != null) {
            Player p = this.level().getPlayerByUUID(this.targetUuid);
            if (p != null && p.isAlive()) return p;
        }
        return this.level().getNearestPlayer(this, 128.0D);
    }

    private void beginIntro(Player player) {
        setState(STATE_INTRO);
        this.stateTicks = 0;
        this.repathCooldown = 0;
        this.crunchPlayed = false;
        this.targetUuid = player.getUUID();
        this.getNavigation().stop();
        this.setDeltaMovement(0, this.getDeltaMovement().y, 0);

        player.displayClientMessage(Component.literal("ERR_ММихаилл - НЕЕЕЕЕЕЕЕ-Е-Е-ЕЕ"), false);

        if (player instanceof ServerPlayer sp) {
            PacketDistributor.sendToPlayer(sp, new MikhailIntroPayload(this.getId()));
        }
    }

    private void freezeAndLook(Player player) {
        player.setDeltaMovement(0, 0, 0);
        player.hurtMarked = true;
        player.setSprinting(false);
        forceLook(player);
    }

    private void forceLook(Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 target = this.getBoundingBox().getCenter();
        double dx = target.x - eye.x;
        double dy = target.y - eye.y;
        double dz = target.z - eye.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);

        float yaw = (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
        float pitch = (float) (-(Mth.atan2(dy, horizontal) * (180.0D / Math.PI)));

        player.setYRot(yaw);
        player.setYHeadRot(yaw);
        player.setXRot(pitch);
        player.yRotO = yaw;
        player.yHeadRotO = yaw;
        player.xRotO = pitch;
    }

    private void face(Player player) {
        double dx = player.getX() - this.getX();
        double dz = player.getZ() - this.getZ();
        float yaw = (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
        this.setYRot(yaw);
        this.setYHeadRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("State", getState());
        tag.putInt("Variant", getVariant());
        tag.putInt("StateTicks", this.stateTicks);
        tag.putBoolean("Kicked", this.kicked);
        if (this.targetUuid != null) tag.putUUID("Target", this.targetUuid);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setState(tag.getInt("State"));
        setVariant(tag.getInt("Variant"));
        this.stateTicks = tag.getInt("StateTicks");
        this.kicked = tag.getBoolean("Kicked");
        this.targetUuid = tag.hasUUID("Target") ? tag.getUUID("Target") : null;
    }

    private static final RawAnimation STALK = RawAnimation.begin().thenLoop("stalk");
    private static final RawAnimation HELP = RawAnimation.begin().thenLoop("help");
    private static final RawAnimation TRANSFORM = RawAnimation.begin().thenPlay("transform");
    private static final RawAnimation ANGRY = RawAnimation.begin().thenPlay("angry");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "behavior", 3, state -> switch (getState()) {
            case STATE_INTRO -> state.setAndContinue(TRANSFORM);
            case STATE_ANGRY -> state.setAndContinue(ANGRY);
            case STATE_CHASE -> state.setAndContinue(WALK);
            default -> state.setAndContinue(getVariant() == 0 ? STALK : HELP);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
