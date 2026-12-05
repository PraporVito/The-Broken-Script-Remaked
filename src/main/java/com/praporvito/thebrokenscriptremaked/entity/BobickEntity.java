package com.praporvito.thebrokenscriptremaked.entity;

import com.praporvito.thebrokenscriptremaked.client.BobickChaseSound;
import com.praporvito.thebrokenscriptremaked.client.HorrorMusicSystem;
import com.praporvito.thebrokenscriptremaked.network.BobickCrashPayload;
import com.praporvito.thebrokenscriptremaked.sound.ModSounds;
import com.praporvito.thebrokenscriptremaked.util.BanUtil;
import com.praporvito.thebrokenscriptremaked.util.ReachabilityUtil;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class BobickEntity extends PathfinderMob implements GeoEntity, ITbsLookable {
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private static final EntityDataAccessor<Integer> DATA_TEXTURE_STATE = SynchedEntityData.defineId(BobickEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> DATA_IS_CHASING = SynchedEntityData.defineId(BobickEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Boolean> DATA_IS_SEEING_PLAYER = SynchedEntityData.defineId(BobickEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Boolean> DATA_RESPAWNING = SynchedEntityData.defineId(BobickEntity.class, EntityDataSerializers.BOOLEAN);
   // Synced so the client animation controller knows exactly when the angry animation
   // should play/hold instead of guessing from tickCount.
   private static final EntityDataAccessor<Integer> DATA_ANGRY_TIME = SynchedEntityData.defineId(BobickEntity.class, EntityDataSerializers.INT);
   private boolean hasSpawned = false;
   private int spawnTimer = 0;
   private int respawnTicks = 0;
   private int respawnCooldown = 0;
   private int outOfReachTicks = 0;
   private ReachabilityUtil.Result currentReach = ReachabilityUtil.Result.WALK;
   private Vec3 lastKnownPlayerPos = Vec3.ZERO;
   private final Set<UUID> caughtPlayers = new HashSet<>();
   private BobickChaseSound chaseSound;
   private static final float BASE_SPEED = 0.45F;
   private static final float MAX_SPEED = 0.75F;
   // Animation timings (bobick.animation.json, 20 ticks = 1 second):
   //   spawn = 0.75 s -> the spawn pose lasts exactly 15 ticks.
   //   angry = 2.25 s -> the reveal pose plays for exactly 45 ticks.
   private static final int SPAWN_DURATION = 15;
   private static final int ANGRY_DURATION = 45;
   // Teleporting to the player when they cannot be reached (same system as IntegrityWeak).
   private static final int RESPAWN_DURATION = SPAWN_DURATION;
   private static final int RESPAWN_COOLDOWN = 100;
   private static final int OUT_OF_REACH_CHECK_INTERVAL = 10;
   private static final int OUT_OF_REACH_TICKS = 40;
   private static final double OUT_OF_REACH_HORIZONTAL = 48.0;
   private static final RawAnimation SPAWN = RawAnimation.begin().thenPlay("spawn");
   private static final RawAnimation STALK = RawAnimation.begin().thenLoop("stalk");
   private static final RawAnimation ANGRY = RawAnimation.begin().thenPlay("angry");
   private static final RawAnimation RUN = RawAnimation.begin().thenLoop("run");
   private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");

   public BobickEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
      super(entityType, level);
      this.setPersistenceRequired();
   }

   public static Builder createAttributes() {
      return PathfinderMob.createMobAttributes()
         .add(Attributes.MAX_HEALTH, 100.0)
         .add(Attributes.MOVEMENT_SPEED, 0.45F)
         .add(Attributes.FOLLOW_RANGE, 64.0)
         .add(Attributes.STEP_HEIGHT, 3.0)
         .add(Attributes.ATTACK_DAMAGE, 1000.0)
         .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
         .add(Attributes.ARMOR, 20.0);
   }

   public boolean removeWhenFarAway(double distance) {
      return false;
   }

   protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
      super.defineSynchedData(builder);
      builder.define(DATA_TEXTURE_STATE, 0);
      builder.define(DATA_IS_CHASING, false);
      builder.define(DATA_IS_SEEING_PLAYER, false);
      builder.define(DATA_RESPAWNING, false);
      builder.define(DATA_ANGRY_TIME, 0);
   }

   protected BodyRotationControl createBodyControl() {
      return new BodyRotationControl(this) {
         public void clientTick() {
            BobickEntity.this.setYBodyRot(BobickEntity.this.getYHeadRot());
            BobickEntity.this.yBodyRotO = BobickEntity.this.getYHeadRot();
         }
      };
   }

   @Override
   public void onPlayerLookedAt(Player player, boolean isDirectLook) {
      if (!this.level().isClientSide) {
         if (isDirectLook && !this.isChasing()) {
            this.startAnger();
         }
      }
   }

   public void tick() {
      super.tick();
      if (this.level().isClientSide) {
         if (this.tickCount == 1) {
            HorrorMusicSystem.triggerSpawnMusic();
         }

         if (this.isChasing() && (this.chaseSound == null || this.chaseSound.isStopped())) {
            this.chaseSound = new BobickChaseSound(this);
            Minecraft.getInstance().getSoundManager().play(this.chaseSound);
         }
      }

      if (this.tickCount == 1 && !this.hasSpawned) {
         this.level().playSound(null, this.blockPosition(), (SoundEvent)ModSounds.BOBICK_SPAWN.get(), SoundSource.HOSTILE, 1.0F, 1.0F);
      }

      if (!this.hasSpawned) {
         // Hold the spawn animation for its full duration before Bobick starts moving.
         this.spawnTimer++;
         this.getNavigation().stop();
         this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
         if (this.spawnTimer >= SPAWN_DURATION) {
            this.hasSpawned = true;
         }
      } else if (this.isRespawning()) {
         this.tickRespawn();
      } else {
         if (!this.level().isClientSide && this.getAngryTime() > 0) {
            this.setAngryTime(this.getAngryTime() - 1);
         }

         Player player = this.level().getNearestPlayer(this, 64.0);
         if (player != null) {
            double dist = (double)this.distanceTo(player);
            if (!this.level().isClientSide && dist <= 6.0 && !this.isChasing()) {
               this.startAnger();
            }

            if (this.isChasing()) {
               boolean canSee = this.hasCustomLineOfSight(player);
               this.setSeeingPlayer(canSee);
               if (canSee) {
                  this.lastKnownPlayerPos = player.position();
               }

               if (!this.level().isClientSide) {
                  if (this.respawnCooldown > 0) {
                     this.respawnCooldown--;
                  }

                  this.updateReachability(player);

                  if (this.getAngryTime() > 0) {
                     // The angry reveal has priority; do not teleport in the middle of it.
                     this.outOfReachTicks = 0;
                  } else if (this.respawnCooldown <= 0 && this.tickOutOfReach(player)) {
                     if (this.level() instanceof ServerLevel serverLevel) {
                        this.beginRespawn(serverLevel, player);
                        return;
                     }
                  }
               }

               if (this.getAngryTime() > 0) {
                  // Bobick stands still and glares while the angry animation plays,
                  // so he does not slide around in the reveal pose.
                  this.getNavigation().stop();
                  Vec3 motion = this.getDeltaMovement();
                  this.setDeltaMovement(0.0, motion.y, 0.0);
                  this.getLookControl().setLookAt(player, 90.0F, 90.0F);
               } else {
                  Vec3 target = canSee ? player.position() : this.lastKnownPlayerPos;
                  if (!this.level().isClientSide && (!canSee || this.horizontalCollision)) {
                     BlockPos frontPos = this.blockPosition().relative(this.getDirection(), 1);

                     for (int yOffset = 0; yOffset < 3; yOffset++) {
                        BlockPos targetPos = frontPos.above(yOffset);
                        BlockState state = this.level().getBlockState(targetPos);
                        if (!state.isAir() && state.getDestroySpeed(this.level(), targetPos) >= 0.0F) {
                           if (state.getBlock() instanceof DoorBlock) {
                              DoubleBlockHalf half = (DoubleBlockHalf)state.getValue(DoorBlock.HALF);
                              if (half == DoubleBlockHalf.LOWER) {
                                 this.level().destroyBlock(targetPos.above(), false);
                              } else {
                                 this.level().destroyBlock(targetPos.below(), false);
                              }
                           }

                           this.level().destroyBlock(targetPos, false);
                        }
                     }
                  }

                  float fraction = (float)Math.max(0.0, Math.min(1.0, (30.0 - dist) / 30.0));
                  float targetSpeed = 0.45F + 0.3F * fraction;
                  this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue((double)targetSpeed);
                  if (dist <= 3.0 && player instanceof ServerPlayer sp && !this.caughtPlayers.contains(sp.getUUID())) {
                     this.caughtPlayers.add(sp.getUUID());
                     this.killKickAndBan(sp);
                  }

                  if (target != Vec3.ZERO) {
                     if (this.currentReach == ReachabilityUtil.Result.BREAK) {
                        // Vanilla pathfinding cannot route through blocks; push straight
                        // at the player and carve a tunnel instead of getting stuck.
                        this.getNavigation().stop();
                        this.getMoveControl().setWantedPosition(player.getX(), player.getY(), player.getZ(), 1.0);
                        if (!this.level().isClientSide && this.tickCount % 5 == 0) {
                           this.breakBlocksTowards(player);
                        }
                     } else if (!this.horizontalCollision && !this.getNavigation().isDone()) {
                        this.getNavigation().moveTo(target.x, target.y, target.z, 1.0);
                     } else {
                        this.getMoveControl().setWantedPosition(target.x, target.y, target.z, 1.0);
                     }

                     if (canSee) {
                        this.getLookControl().setLookAt(player, 90.0F, 90.0F);
                     }
                  }

                  if (this.horizontalCollision) {
                     Vec3 motion = this.getDeltaMovement();
                     this.setDeltaMovement(motion.x, 0.25, motion.z);
                  }
               }
            } else {
               this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.45F);
               this.setSeeingPlayer(false);
               // Even while stalking, Bobick keeps staring at the player.
               this.getLookControl().setLookAt(player, 90.0F, 90.0F);
            }
         }
      }
   }

   private boolean hasCustomLineOfSight(Player player) {
      Vec3 start = this.getEyePosition();
      Vec3 end = player.getEyePosition();
      Vec3 dir = end.subtract(start).normalize();
      double distance = start.distanceTo(end);

      for (double d = 0.0; d < distance; d += 0.5) {
         Vec3 checkPos = start.add(dir.scale(d));
         BlockPos pos = BlockPos.containing(checkPos);
         BlockState state = this.level().getBlockState(pos);
         if (state.isSolidRender(this.level(), pos)) {
            return false;
         }
      }

      return true;
   }

   /**
    * Carves the blocks between Bobick and the player. Used when the target is only
    * reachable by tunnelling through blocks.
    */
   private void breakBlocksTowards(Player player) {
      int stepX = (int)Math.signum(player.getX() - this.getX());
      int stepZ = (int)Math.signum(player.getZ() - this.getZ());
      BlockPos base = this.blockPosition();
      int dy = player.blockPosition().getY() - base.getY();

      // If the player is right above Bobick, open the ceiling as well.
      if (dy > 1) {
         this.destroyBreakable(base.above(2));
         this.destroyBreakable(base.above(3));
      }

      if (stepX == 0 && stepZ == 0) {
         return;
      }

      // When the player is above, keep the block at foot level in front: that is the
      // step Bobick climbs onto. Carving it out would make him tunnel into the ground
      // underneath the player instead of climbing up to them.
      int minY = dy >= 1 ? 1 : 0;
      for (int y = minY; y < 4; y++) {
         this.destroyBreakable(base.offset(stepX, y, stepZ));
         if (stepX != 0 && stepZ != 0) {
            this.destroyBreakable(base.offset(stepX, y, 0));
            this.destroyBreakable(base.offset(0, y, stepZ));
         }
      }
   }

   private void destroyBreakable(BlockPos pos) {
      BlockState state = this.level().getBlockState(pos);
      if (state.isAir() || state.getDestroySpeed(this.level(), pos) < 0.0F) {
         return;
      }

      if (state.getBlock() instanceof DoorBlock) {
         DoubleBlockHalf half = (DoubleBlockHalf)state.getValue(DoorBlock.HALF);
         if (half == DoubleBlockHalf.LOWER) {
            this.level().destroyBlock(pos.above(), false);
         } else {
            this.level().destroyBlock(pos.below(), false);
         }
      }

      this.level().destroyBlock(pos, false);
   }

   private void killKickAndBan(ServerPlayer player) {
      player.hurt(player.damageSources().mobAttack(this), Float.MAX_VALUE);
      String crashTitle = "LWJGL";
      String crashMessage = "GLFW Error 65542: WGL: The driver does not appear to support OpenGL\n\nYOU WILL BECOME ONE OF US-S-S-S-S\nBOBICK IS ALREADY HERE.";
      String iconResource = "textures/gui/lwjgl_icon.png";
      String soundResource = "sounds/jumpscare.wav";
      PacketDistributor.sendToPlayer(
         player, new BobickCrashPayload(crashTitle, crashMessage, iconResource, soundResource, 20, true, 2500, true, true), new CustomPacketPayload[0]
      );
      if (player.getServer() != null) {
         player.getServer().tell(new TickTask(player.getServer().getTickCount() + 100, () -> {
            BanUtil.permanentlyBan(player, "§4Бобик тебя достал. Навсегда.");
            if (player.getServer().getPlayerList().getPlayer(player.getUUID()) != null) {
               player.connection.disconnect(Component.literal("YOU WILL BECOME ONE OF US-S-S-S-S\nBOBICK IS COMMMMMIIIINGGGGGG. . ."));
            }
         }));
      }

      this.discard();
   }

   public boolean isChasing() {
      return (Boolean)this.entityData.get(DATA_IS_CHASING);
   }

   public void setChasing(boolean chasing) {
      this.entityData.set(DATA_IS_CHASING, chasing);
   }

   public int getAngryTime() {
      return (Integer)this.entityData.get(DATA_ANGRY_TIME);
   }

   public void setAngryTime(int ticks) {
      this.entityData.set(DATA_ANGRY_TIME, Math.max(0, ticks));
   }

   /**
    * Starts the reveal: Bobick turns angry, plays the full angry animation and
    * only then begins chasing with run/idle.
    */
   private void startAnger() {
      this.setChasing(true);
      this.setAngryTime(ANGRY_DURATION);
      this.entityData.set(DATA_TEXTURE_STATE, 1);
   }

   public boolean isRespawning() {
      return (Boolean)this.entityData.get(DATA_RESPAWNING);
   }

   private void setRespawning(boolean respawning) {
      this.entityData.set(DATA_RESPAWNING, respawning);
   }

   private void tickRespawn() {
      this.getNavigation().stop();
      this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);

      Player player = this.level().getNearestPlayer(this, 64.0);
      if (player != null) {
         this.getLookControl().setLookAt(player, 90.0F, 90.0F);
      }

      if (!this.level().isClientSide) {
         this.respawnTicks++;
         if (this.respawnTicks >= RESPAWN_DURATION) {
            this.setRespawning(false);
            this.respawnTicks = 0;
            this.respawnCooldown = RESPAWN_COOLDOWN;
            this.outOfReachTicks = 0;
            this.currentReach = ReachabilityUtil.Result.WALK;
         }
      }
   }

   /**
    * Same reachability system as IntegrityWeak: normally reachable, only reachable while
    * breaking blocks, or not reachable at all.
    */
   private void updateReachability(Player player) {
      if (this.tickCount % OUT_OF_REACH_CHECK_INTERVAL != 0) {
         return;
      }

      double horizontal = Math.sqrt(this.distanceToSqr(player.getX(), this.getY(), player.getZ()));
      if (horizontal > OUT_OF_REACH_HORIZONTAL) {
         this.currentReach = ReachabilityUtil.Result.WALK;
         return;
      }

      Path path = this.getNavigation().createPath(player, 0);
      if (path != null && path.canReach()) {
         this.currentReach = ReachabilityUtil.Result.WALK;
         return;
      }

      ReachabilityUtil.Result result = ReachabilityUtil.evaluate(
         (ServerLevel)this.level(), this.blockPosition(), player.blockPosition(), this.requiredClearance(), this.maxStepUp(), 3
      );
      this.currentReach = result == ReachabilityUtil.Result.WALK ? ReachabilityUtil.Result.BREAK : result;
   }

   private boolean tickOutOfReach(Player player) {
      double horizontal = Math.sqrt(this.distanceToSqr(player.getX(), this.getY(), player.getZ()));
      if (this.currentReach != ReachabilityUtil.Result.NONE || horizontal > OUT_OF_REACH_HORIZONTAL) {
         this.outOfReachTicks = 0;
         return false;
      }

      this.outOfReachTicks++;
      return this.outOfReachTicks >= OUT_OF_REACH_TICKS;
   }

   private int maxStepUp() {
      return Math.max(1, Mth.floor(this.getAttributeValue(Attributes.STEP_HEIGHT)));
   }

   private int requiredClearance() {
      return Math.max(2, Mth.ceil(this.getBbHeight()));
   }

   private void beginRespawn(ServerLevel level, Player player) {
      this.setRespawning(true);
      this.respawnTicks = 0;
      this.outOfReachTicks = 0;
      this.currentReach = ReachabilityUtil.Result.WALK;
      this.getNavigation().stop();
      this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);

      BlockPos spot = ReachabilityUtil.findTeleportSpot(
         level, player.blockPosition(), player.getYRot(), this.requiredClearance(), this.maxStepUp(), 3
      );

      if (spot != null) {
         this.teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
      } else {
         this.teleportTo(player.getX(), player.getY(), player.getZ());
      }

      this.getLookControl().setLookAt(player, 90.0F, 90.0F);
   }

   public boolean isSeeingPlayer() {
      return (Boolean)this.entityData.get(DATA_IS_SEEING_PLAYER);
   }

   public void setSeeingPlayer(boolean seeing) {
      this.entityData.set(DATA_IS_SEEING_PLAYER, seeing);
   }

   public int getTextureState() {
      return (Integer)this.entityData.get(DATA_TEXTURE_STATE);
   }

   public void addAdditionalSaveData(CompoundTag compound) {
      super.addAdditionalSaveData(compound);
      compound.putBoolean("IsChasing", this.isChasing());
      compound.putInt("TextureState", this.getTextureState());
      compound.putBoolean("HasSpawned", this.hasSpawned);
   }

   public void readAdditionalSaveData(CompoundTag compound) {
      super.readAdditionalSaveData(compound);
      this.setChasing(compound.getBoolean("IsChasing"));
      this.entityData.set(DATA_TEXTURE_STATE, compound.getInt("TextureState"));
      this.hasSpawned = compound.getBoolean("HasSpawned");
   }

   public void registerControllers(ControllerRegistrar controllers) {
      controllers.add(new AnimationController(this, "behavior", 3, state -> {
         if (!this.hasSpawned || this.isRespawning()) {
            return state.setAndContinue(SPAWN);
         } else if (this.getAngryTime() > 0) {
            return state.setAndContinue(ANGRY);
         } else if (!this.isChasing()) {
            return state.setAndContinue(STALK);
         } else {
            return state.isMoving() ? state.setAndContinue(RUN) : state.setAndContinue(IDLE);
         }
      }));
   }

   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
