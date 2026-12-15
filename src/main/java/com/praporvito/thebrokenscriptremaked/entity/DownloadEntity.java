package com.praporvito.thebrokenscriptremaked.entity;

import com.praporvito.thebrokenscriptremaked.sound.ModSounds;
import com.praporvito.thebrokenscriptremaked.util.EntityVisionUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class DownloadEntity extends PathfinderMob implements GeoEntity, ITbsLookable {

    private static final EntityDataAccessor<Boolean> DATA_TRIGGERED =
            SynchedEntityData.defineId(DownloadEntity.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private static final RawAnimation IDLE_SHAKE = RawAnimation.begin().thenLoop("idle1");
    private static final RawAnimation IDLE_SWAY = RawAnimation.begin().thenLoop("idle2");

    private int vanishTimer = 0;

    public DownloadEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        this.setNoGravity(true);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TRIGGERED, false);
    }

    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                DownloadEntity.this.setYBodyRot(DownloadEntity.this.getYHeadRot());
                DownloadEntity.this.yBodyRotO = DownloadEntity.this.getYHeadRot();
            }
        };
    }

    public boolean isTriggered() {
        return this.entityData.get(DATA_TRIGGERED);
    }

    public void setTriggered(boolean triggered) {
        this.entityData.set(DATA_TRIGGERED, triggered);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    public boolean isInvulnerable() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public void onPlayerLookedAt(Player player, boolean isDirectLook) {
        if (!this.level().isClientSide && !isTriggered()) {
            triggerScare(player);
        }
    }

    private void triggerScare(Player player) {
        setTriggered(true);
        this.vanishTimer = 12; // 0.6 сек тряски перед исчезновением

        if (player instanceof ServerPlayer sp) {
            sp.playNotifySound(ModSounds.THE_END_IS_NEAR.get(), SoundSource.HOSTILE, 1.5F, 0.55F);
            sp.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 35, 0, false, false, false));
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;

        Player nearest = this.level().getNearestPlayer(this, 64.0);
        if (nearest == null || !nearest.isAlive()) {
            this.discard();
            return;
        }

        // Всегда повёрнут лицом к игроку
        EntityVisionUtil.faceTarget(this, nearest);

        if (isTriggered()) {
            this.vanishTimer--;
            if (this.vanishTimer <= 0) {
                this.discard();
            }
            return;
        }

        // Если игрок подошёл вплотную (< 3.5 блоков) или поймал в FOV
        if (this.distanceToSqr(nearest) <= 12.25D || EntityVisionUtil.isPlayerLookingAt(nearest, this, 32.0D)) {
            triggerScare(nearest);
            return;
        }

        // Если игрок так и не обернулся за 15 секунд — исчезаем
        if (this.tickCount >= 300) {
            this.discard();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Triggered", isTriggered());
        tag.putInt("VanishTimer", this.vanishTimer);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setTriggered(tag.getBoolean("Triggered"));
        this.vanishTimer = tag.getInt("VanishTimer");
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main_controller", 1, state ->
                state.setAndContinue(isTriggered() ? IDLE_SHAKE : IDLE_SWAY)
        ));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
