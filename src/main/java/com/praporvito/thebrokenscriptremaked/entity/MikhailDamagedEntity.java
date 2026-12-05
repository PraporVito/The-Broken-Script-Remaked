package com.praporvito.thebrokenscriptremaked.entity;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Повреждённый Михаил: не может ходить, только наблюдает издалека.
 * Использует повреждённую geo-модель и повреждённую анимацию stalk.
 */
public class MikhailDamagedEntity extends PathfinderMob implements GeoEntity, ITbsLookable {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public MikhailDamagedEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 80.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.0D)
                .add(Attributes.FOLLOW_RANGE, 128.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    public void onPlayerLookedAt(Player player, boolean isDirectLook) {
        // Только наблюдает.
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;

        this.getNavigation().stop();
        this.setDeltaMovement(0, this.getDeltaMovement().y, 0);

        Player player = this.level().getNearestPlayer(this, 128.0D);
        if (player == null) return;

        double dx = player.getX() - this.getX();
        double dz = player.getZ() - this.getZ();
        float yaw = (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
        this.setYRot(yaw);
        this.setYHeadRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
    }

    private static final RawAnimation STALK = RawAnimation.begin().thenLoop("stalk");

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "behavior", 5, state -> state.setAndContinue(STALK)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
