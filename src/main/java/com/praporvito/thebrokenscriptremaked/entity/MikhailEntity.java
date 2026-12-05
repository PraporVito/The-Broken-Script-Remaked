package com.praporvito.thebrokenscriptremaked.entity;

import com.praporvito.thebrokenscriptremaked.world.MikhailProgress;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Обычный Михаил: ванильная модель игрока и её анимации.
 * Стоит далеко и наблюдает, при попадании в FOV идёт к игроку,
 * а подойдя ближе 5 блоков — умирает.
 */
public class MikhailEntity extends PathfinderMob implements ITbsLookable {
    private static final EntityDataAccessor<Boolean> DATA_WALKING =
            SynchedEntityData.defineId(MikhailEntity.class, EntityDataSerializers.BOOLEAN);

    public MikhailEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.FOLLOW_RANGE, 128.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_WALKING, false);
    }

    public boolean isWalking() { return this.entityData.get(DATA_WALKING); }
    public void setWalking(boolean walking) { this.entityData.set(DATA_WALKING, walking); }

    @Override
    public void onPlayerLookedAt(Player player, boolean isDirectLook) {
        if (this.level().isClientSide) return;
        if (!this.isWalking()) {
            this.setWalking(true);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;

        Player player = this.level().getNearestPlayer(this, 128.0D);
        if (player == null) return;

        face(player);

        double dist = this.distanceTo(player);
        if (dist <= 5.0D) {
            this.getNavigation().stop();
            this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
            this.hurt(this.damageSources().generic(), Float.MAX_VALUE);
            return;
        }

        if (this.isWalking()) {
            this.getNavigation().moveTo(player, 1.0D);
            this.getLookControl().setLookAt(player, 90.0F, 90.0F);
        } else {
            this.getNavigation().stop();
            this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
            MikhailProgress progress = MikhailProgress.get(serverLevel);
            if (progress.phase == 0) {
                progress.phase = 1;
                progress.damagedSpawnDay = serverLevel.getDayTime() / 24000L + 1L;
                progress.setDirty();
            }
        }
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
        tag.putBoolean("Walking", this.isWalking());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.setWalking(tag.getBoolean("Walking"));
    }
}
