package com.praporvito.thebrokenscriptremaked.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.*;
import software.bernie.geckolib.util.GeckoLibUtil;

public abstract class AbstractIntegrityEntity extends PathfinderMob implements GeoEntity, ITbsLookable {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    protected static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(AbstractIntegrityEntity.class, EntityDataSerializers.INT);

    public AbstractIntegrityEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        this.setPersistenceRequired();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STATE, 0);
    }

    public abstract boolean isBoss();

    public int getState() { return this.entityData.get(DATA_STATE); }
    public void setState(int state) { this.entityData.set(DATA_STATE, state); }

    @Override
    public void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putInt("State", this.getState());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        this.setState(compound.getInt("State"));
    }

    @Override
    public void onPlayerLookedAt(Player player, boolean isDirectLook) {
        // Пустая реализация по умолчанию
    }

    protected static final RawAnimation STALK = RawAnimation.begin().thenLoop("stalk");
    protected static final RawAnimation ANGRY = RawAnimation.begin().thenPlay("angry");
    protected static final RawAnimation CHASERUN = RawAnimation.begin().thenLoop("chaserun");
    protected static final RawAnimation CHASEIDLE = RawAnimation.begin().thenLoop("chaseidle");

    protected static final RawAnimation SPAWN = RawAnimation.begin().thenPlay("spawn");

    protected static final RawAnimation BOSS_WALK = RawAnimation.begin().thenLoop("bosswalk");
    protected static final RawAnimation BOSS_IDLE = RawAnimation.begin().thenLoop("bossidle");
    protected static final RawAnimation BOSS_FLY = RawAnimation.begin().thenLoop("bossfly");
    protected static final RawAnimation BOSS_TRANSITION = RawAnimation.begin().thenPlay("bossphase1transition");
    protected static final RawAnimation BOSS_SPEECH1 = RawAnimation.begin().thenLoop("bossspech");
    protected static final RawAnimation BOSS_SPEECH2 = RawAnimation.begin().thenLoop("bossspech");
    protected static final RawAnimation BOSS_SKILL1 = RawAnimation.begin().thenPlayAndHold("bossskill1");
    protected static final RawAnimation BOSS_SKILL2 = RawAnimation.begin().thenPlayAndHold("bossskill2");
    protected static final RawAnimation BOSS_SKILL3 = RawAnimation.begin().thenPlayAndHold("bossskill3");

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "behavior", 5, state -> {
            int currentState = this.getState();

            if (isBoss()) {
                return switch (currentState) {
                    case 10 -> state.setAndContinue(SPAWN);
                    case 11 -> state.setAndContinue(BOSS_SPEECH1);
                    case 16 -> state.setAndContinue(BOSS_SPEECH2);
                    case 12 -> state.setAndContinue(BOSS_TRANSITION);
                    case 13, 14, 17, 18, 19 -> state.setAndContinue(BOSS_FLY);
                    case 15 -> state.isMoving() ? state.setAndContinue(BOSS_WALK) : state.setAndContinue(BOSS_IDLE);
                    case 20 -> state.setAndContinue(BOSS_SKILL1);
                    case 21 -> state.setAndContinue(BOSS_SKILL2);
                    case 22 -> state.setAndContinue(BOSS_SKILL3);
                    default -> state.setAndContinue(STALK);
                };
            } else {
                if (currentState == 1) return state.setAndContinue(ANGRY);
                if (currentState == 2) return state.isMoving() ? state.setAndContinue(CHASERUN) : state.setAndContinue(CHASEIDLE);
                return state.setAndContinue(STALK);
            }
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}