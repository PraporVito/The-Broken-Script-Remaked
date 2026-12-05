package com.praporvito.thebrokenscriptremaked.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public class DisruptEntity extends PathfinderMob implements GeoEntity {

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private static final RawAnimation SCARY_CRAWL_WALK = RawAnimation.begin().thenLoop("scarycrawlwalk");
    private static final RawAnimation SCARY_CRAWL_IDLE = RawAnimation.begin().thenLoop("scarycrawlidle");

    public DisruptEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 60.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24F)
                .add(Attributes.FOLLOW_RANGE, 128.0)
                .add(Attributes.ATTACK_DAMAGE, 8.0)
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
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            Player nearest = this.level().getNearestPlayer(this, 128.0);
            if (nearest != null && nearest.isAlive()) {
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
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "crawl_controller", 4, state -> {
            if (this.getTarget() != null || state.isMoving()) {
                return state.setAndContinue(SCARY_CRAWL_WALK);
            }
            return state.setAndContinue(SCARY_CRAWL_IDLE);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}