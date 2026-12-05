package com.praporvito.thebrokenscriptremaked.entity;

import com.praporvito.thebrokenscriptremaked.network.BobickCrashPayload;
import com.praporvito.thebrokenscriptremaked.sound.ModSounds;
import com.praporvito.thebrokenscriptremaked.util.BanUtil;
import com.praporvito.thebrokenscriptremaked.util.ReachabilityUtil;
import java.util.Random;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.TickTask;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar;
import software.bernie.geckolib.util.GeckoLibUtil;

public class IntegrityWeakEntity extends PathfinderMob implements GeoEntity, ITbsLookable {
   private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
   private static final Random RANDOM = new Random();

   public static final int STATE_IDLE = 0;
   public static final int STATE_ANGRY = 1;
   public static final int STATE_CHASE = 2;
   public static final int STATE_CAPTURE = 10;
   public static final int STATE_DARK = 11;
   public static final int STATE_BOSS_CHASE = 12;
   public static final int STATE_BOSS_RESPAWN = 13;

   private static final int SPAWN_DURATION = 108;
   private static final int ANGRY_DURATION = 70;
   private static final int CAPTURE_DURATION = 740; // integrityspeech.ogg - 37 seconds
   private static final int DARK_DURATION = 50; // a couple of seconds of black screen
   private static final int BOSS_EVENT_DURATION = 1200; // 60 seconds from the teleport
   private static final float BOSS_TRIGGER_CHANCE = 0.9F; // 1% chance when looked at
   private static final double BOSS_TELEPORT_MIN = 90.0;
   private static final double BOSS_TELEPORT_MAX = 115.0;

   // If the player is hiding somewhere unreachable (a tower, a pillar, a roof...),
   // the boss teleports next to them and plays the spawn animation before continuing the chase.
   private static final int RESPAWN_DURATION = 130; // 6.5 seconds of the spawn animation
   private static final int OUT_OF_REACH_CHECK_INTERVAL = 10; // reachability analysis every 10 ticks
   private static final int OUT_OF_REACH_TICKS = 40; // 2 seconds of being unreachable before the teleport
   private static final double OUT_OF_REACH_HORIZONTAL = 64.0; // only when the player is actually nearby
   private static final int RESPAWN_COOLDOWN = 100; // 5 seconds to avoid a teleport loop

   private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(IntegrityWeakEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Integer> DATA_IDLE_VARIANT = SynchedEntityData.defineId(IntegrityWeakEntity.class, EntityDataSerializers.INT);
   private static final EntityDataAccessor<Boolean> DATA_HAS_SPAWNED = SynchedEntityData.defineId(IntegrityWeakEntity.class, EntityDataSerializers.BOOLEAN);
   private static final EntityDataAccessor<Boolean> DATA_IS_BOSS = SynchedEntityData.defineId(IntegrityWeakEntity.class, EntityDataSerializers.BOOLEAN);

   private int lastLookedAtTick = -100;
   private int lookTicks = 0;
   private int chaseTimer = 0;
   private boolean hasPlayedCrunch = false;
   private int spawnTicks = 0;
   private boolean hasRolledFovTeleport = false;

   private int bossActionTimer = 0;
   private UUID targetPlayerUUID;
   private Vec3 lastKnownPlayerPos = Vec3.ZERO;
   private int searchTicks = 0;

   private int respawnTicks = 0;
   private int outOfReachTicks = 0;
   private int respawnCooldown = 0;
   private ReachabilityUtil.Result currentReach = ReachabilityUtil.Result.WALK;
   private boolean hasCaughtPlayer = false;

   private static final RawAnimation SPAWN = RawAnimation.begin().thenPlay("spawn");
   private static final RawAnimation IDLE1 = RawAnimation.begin().thenLoop("idle1");
   private static final RawAnimation IDLE2 = RawAnimation.begin().thenLoop("idle2");
   private static final RawAnimation ANGRY = RawAnimation.begin().thenPlay("angry");
   private static final RawAnimation CHASE_RUN = RawAnimation.begin().thenLoop("chaserun");
   private static final RawAnimation CHASE_IDLE = RawAnimation.begin().thenLoop("chaseidle");
   private static final RawAnimation SCARY_CRAWL_WALK = RawAnimation.begin().thenLoop("scarycrawlwalk");
   private static final RawAnimation SCARY_CRAWL_IDLE = RawAnimation.begin().thenLoop("scarycrawlidle");
   private static final RawAnimation SCARY = RawAnimation.begin().thenLoop("scary");

   public IntegrityWeakEntity(EntityType<? extends PathfinderMob> type, Level level) {
      super(type, level);
      this.setPersistenceRequired();
   }

   public static Builder createAttributes() {
      return PathfinderMob.createMobAttributes()
         .add(Attributes.MAX_HEALTH, 100.0)
         .add(Attributes.MOVEMENT_SPEED, 0.45)
         .add(Attributes.FOLLOW_RANGE, 128.0)
         .add(Attributes.ATTACK_DAMAGE, 15.0)
         .add(Attributes.STEP_HEIGHT, 1.5)
         .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
   }

   @Override
   public boolean removeWhenFarAway(double distance) {
      return false;
   }

   @Override
   protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
      super.defineSynchedData(builder);
      builder.define(DATA_STATE, STATE_IDLE);
      builder.define(DATA_IDLE_VARIANT, RANDOM.nextInt(2));
      builder.define(DATA_HAS_SPAWNED, false);
      builder.define(DATA_IS_BOSS, false);
   }

   public int getState() {
      return this.entityData.get(DATA_STATE);
   }

   public void setState(int state) {
      this.entityData.set(DATA_STATE, state);
   }

   public int getIdleVariant() {
      return this.entityData.get(DATA_IDLE_VARIANT);
   }

   public boolean getHasSpawned() {
      return this.entityData.get(DATA_HAS_SPAWNED);
   }

   public void setHasSpawned(boolean value) {
      this.entityData.set(DATA_HAS_SPAWNED, value);
   }

   public boolean getIsBoss() {
      return this.entityData.get(DATA_IS_BOSS);
   }

   public void setIsBoss(boolean value) {
      this.entityData.set(DATA_IS_BOSS, value);
      if (value) {
         this.setInvulnerable(true);
         this.setPersistenceRequired();
      }
   }

   @Override
   public void onPlayerLookedAt(Player player, boolean isDirectLook) {
      if (this.level().isClientSide) {
         return;
      }

      this.lastLookedAtTick = this.tickCount;

      if (isDirectLook
         && !this.getIsBoss()
         && this.getHasSpawned()
         && this.getState() == STATE_IDLE
         && !this.hasRolledFovTeleport) {
         this.hasRolledFovTeleport = true;

         if (RANDOM.nextFloat() < BOSS_TRIGGER_CHANCE
            && player instanceof ServerPlayer serverPlayer
            && this.level() instanceof ServerLevel serverLevel) {
            this.startCapture(serverLevel, serverPlayer);
         }
      }
   }

   @Override
   public void tick() {
      super.tick();

      if (this.level().isClientSide) {
         return;
      }

      if (this.getIsBoss()) {
         this.tickBoss();
      } else {
         this.tickNormal();
      }
   }

   private void tickNormal() {
      if (this.tickCount == 1 && !this.getHasSpawned()) {
         this.level().playSound(null, this.blockPosition(), ModSounds.BOBICK_SPAWN.get(), SoundSource.MASTER, 1.0F, 1.0F);
      }

      if (!this.getHasSpawned()) {
         this.getNavigation().stop();
         this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
         this.spawnTicks++;
         if (this.spawnTicks >= SPAWN_DURATION) {
            this.setHasSpawned(true);
         }
         return;
      }

      Player player = this.level().getNearestPlayer(this, 128.0);
      if (player == null) {
         return;
      }

      double dist = this.distanceTo(player);
      this.face(player);

      if (this.getState() == STATE_IDLE) {
         boolean inFov = this.tickCount - this.lastLookedAtTick < 5;

         if (inFov) {
            this.getNavigation().stop();
            this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
            this.lookTicks++;
            if (this.lookTicks >= 20) {
               this.discard();
            }
         } else {
            this.lookTicks = 0;
            this.getNavigation().stop();
            this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
            if (dist < 20.0) {
               this.setState(STATE_ANGRY);
               this.chaseTimer = 0;
               this.hasPlayedCrunch = false;
            }
         }
      } else if (this.getState() == STATE_ANGRY) {
         this.getNavigation().stop();
         this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
         this.chaseTimer++;

         if (!this.hasPlayedCrunch && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.playNotifySound(ModSounds.INTEGRITY_CRUNCH.get(), SoundSource.MASTER, 2.0F, 1.0F);
            this.hasPlayedCrunch = true;
         }

         if (this.chaseTimer >= ANGRY_DURATION) {
            this.setState(STATE_CHASE);
            this.chaseTimer = 0;
         }
      } else if (this.getState() == STATE_CHASE) {
         if (this.horizontalCollision && this.level() instanceof ServerLevel serverLevel) {
            this.breakBlocksInFront(serverLevel);
         }

         this.getNavigation().moveTo(player, 1.2);

         if (dist <= 3.0) {
            this.discard();
         }
      }
   }

   private void startCapture(ServerLevel level, ServerPlayer player) {
      this.setHasSpawned(true);
      this.setIsBoss(true);
      this.targetPlayerUUID = player.getUUID();
      this.lastKnownPlayerPos = player.position();
      this.hasCaughtPlayer = false;
      this.setState(STATE_CAPTURE);
      this.bossActionTimer = 0;
      this.searchTicks = 0;

      this.getNavigation().stop();
      this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
      this.teleportInFrontOf(level, player);
      this.face(player);

      player.playNotifySound(ModSounds.INTEGRITY_SPEECH.get(), SoundSource.MASTER, 2.0F, 1.0F);
   }

   private void tickBoss() {
      if (!(this.level() instanceof ServerLevel level)) {
         return;
      }

      ServerPlayer player = this.resolveTarget(level);
      if (player == null) {
         this.discard();
         return;
      }

      if (!player.isAlive()) {
         this.stopSound(level, ModSounds.INTEGRITY_SPEECH.get());
         this.stopSound(level, ModSounds.TSE_CHASE.get());
         this.discard();
         return;
      }

      int state = this.getState();

      if (state == STATE_CAPTURE) {
         this.bossActionTimer++;
         this.getNavigation().stop();
         this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
         this.face(player);

         if (this.bossActionTimer >= CAPTURE_DURATION) {
            this.beginChase(level, player);
         }
      } else if (state == STATE_DARK) {
         this.bossActionTimer++;
         this.getNavigation().stop();
         this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);

         if (this.bossActionTimer >= DARK_DURATION) {
            this.setState(STATE_BOSS_CHASE);
            this.setInvisible(false);
            this.searchTicks = 0;
         }
      } else if (state == STATE_BOSS_CHASE || state == STATE_BOSS_RESPAWN) {
         // The 60 second timer keeps running even while the boss respawns,
         // otherwise the event drags on past its duration.
         this.bossActionTimer++;

         if (state == STATE_BOSS_CHASE) {
            this.tickBossChase(level, player);
            if (this.isRemoved()) {
               return;
            }
         } else {
            this.respawnTicks++;
            this.getNavigation().stop();
            this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
            this.face(player);

            if (this.respawnTicks >= RESPAWN_DURATION) {
               this.setState(STATE_BOSS_CHASE);
               this.respawnTicks = 0;
               this.outOfReachTicks = 0;
               this.currentReach = ReachabilityUtil.Result.WALK;
               this.respawnCooldown = RESPAWN_COOLDOWN;
               this.lastKnownPlayerPos = player.position();
               this.searchTicks = 0;
            }
         }

         if (this.bossActionTimer >= BOSS_EVENT_DURATION) {
            this.finishEvent(level, player);
         }
      }
   }

   private void beginChase(ServerLevel level, ServerPlayer player) {
      this.stopSound(level, ModSounds.INTEGRITY_SPEECH.get());

      this.setState(STATE_DARK);
      this.bossActionTimer = 0;
      this.searchTicks = 0;
      this.respawnTicks = 0;
      this.outOfReachTicks = 0;
      this.currentReach = ReachabilityUtil.Result.WALK;
      this.respawnCooldown = 0;
      this.lastKnownPlayerPos = player.position();
      this.setInvisible(true);

      this.getNavigation().stop();
      this.teleportFar(level, player);
      this.face(player);

      player.playNotifySound(ModSounds.TSE_CHASE.get(), SoundSource.MASTER, 2.0F, 1.0F);
   }

   private void tickBossChase(ServerLevel level, ServerPlayer player) {
      if (this.respawnCooldown > 0) {
         this.respawnCooldown--;
      }

      this.updateReachability(level, player);

      if (this.respawnCooldown <= 0 && this.tickOutOfReach(player)) {
         this.beginRespawn(level, player);
         return;
      }

      double dist = this.distanceTo(player);
      boolean canSee = this.hasCustomLineOfSight(player);

      if (canSee) {
         this.lastKnownPlayerPos = player.position();
         this.searchTicks = 0;
      } else if (this.lastKnownPlayerPos == Vec3.ZERO) {
         this.lastKnownPlayerPos = player.position();
      } else if (this.position().distanceToSqr(this.lastKnownPlayerPos) < 16.0) {
         this.searchTicks++;
         if (this.searchTicks % 30 == 0) {
            this.lastKnownPlayerPos = this.lastKnownPlayerPos.add(
               (RANDOM.nextDouble() - 0.5) * 20.0, 0.0, (RANDOM.nextDouble() - 0.5) * 20.0
            );
         }
      }

      Vec3 target = this.lastKnownPlayerPos;
      if (canSee && dist < 24.0) {
         target = player.position();
      }

      float fraction = (float)Math.max(0.0, Math.min(1.0, (40.0 - dist) / 40.0));
      this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.60 + 0.30 * fraction);

      if (this.currentReach == ReachabilityUtil.Result.BREAK) {
         // Vanilla pathfinding refuses to route through blocks. When the player is only
         // reachable by tunnelling, push straight at them and carve through the obstacle.
         this.getNavigation().stop();
         this.getMoveControl().setWantedPosition(player.getX(), player.getY(), player.getZ(), 1.0);
         if (this.tickCount % 5 == 0 && (!canSee || this.horizontalCollision)) {
            this.breakBlocksTowards(level, player);
         }
      } else if (target != Vec3.ZERO) {
         this.getNavigation().moveTo(target.x, target.y, target.z, 1.0);
      }

      if (canSee) {
         this.getLookControl().setLookAt(player, 60.0F, 60.0F);
      }

      if (this.horizontalCollision) {
         if (this.currentReach == ReachabilityUtil.Result.BREAK) {
            this.breakBlocksTowards(level, player);
         } else {
            this.breakBlocksInFront(level);
         }
         Vec3 motion = this.getDeltaMovement();
         this.setDeltaMovement(motion.x, 0.25, motion.z);
      }

      if (dist <= 3.0) {
         this.executeJumpscare(level, player);
      }
   }

   /**
    * Re-evaluates every tick interval whether the player is reachable on foot, only by
    * breaking blocks, or not at all. The real pathfinder settles the "on foot" case, the
    * reverse BFS in {@link ReachabilityUtil} settles the other two.
    */
   private void updateReachability(ServerLevel level, ServerPlayer player) {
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
         level, this.blockPosition(), player.blockPosition(), this.requiredClearance(), this.maxStepUp(), 3
      );
      // The pathfinder already failed, so even a BFS "walkable" result needs forced
      // movement (pushing through) - treat it as BREAK instead of WALK.
      this.currentReach = result == ReachabilityUtil.Result.WALK ? ReachabilityUtil.Result.BREAK : result;
   }

   /**
    * Requires a couple of seconds of being genuinely unreachable, so a single failed
    * path attempt (a closed door, a fence, ...) does not trigger the teleport.
    */
   private boolean tickOutOfReach(ServerPlayer player) {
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

   private void beginRespawn(ServerLevel level, ServerPlayer player) {
      this.setState(STATE_BOSS_RESPAWN);
      this.respawnTicks = 0;
      this.outOfReachTicks = 0;
      this.currentReach = ReachabilityUtil.Result.WALK;
      this.getNavigation().stop();
      this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
      this.teleportNear(level, player);
      this.face(player);
   }

   /**
    * Picks a free spot close to the player from which the player is reachable, using the
    * reachability analysis instead of just scanning heights. Falls back to the player's own
    * position for 1x1 pillars where nothing else is standable.
    */
   private void teleportNear(ServerLevel level, ServerPlayer player) {
      BlockPos spot = ReachabilityUtil.findTeleportSpot(
         level, player.blockPosition(), player.getYRot(), this.requiredClearance(), this.maxStepUp(), 3
      );

      if (spot != null) {
         this.teleportTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
         return;
      }

      this.teleportTo(player.getX(), player.getY(), player.getZ());
   }

   /**
    * Boss contact is lethal, with the same jumpscare as IntegrityMonster.
    */
   private void executeJumpscare(ServerLevel level, ServerPlayer player) {
      if (this.hasCaughtPlayer) {
         return;
      }
      this.hasCaughtPlayer = true;

      this.stopSound(level, ModSounds.TSE_CHASE.get());
      player.hurt(player.damageSources().mobAttack(this), Float.MAX_VALUE);
      PacketDistributor.sendToPlayer(player, new BobickCrashPayload(
              "FATAL ERROR", "INTEGRITY HAS FOUND YOU.", "textures/gui/lwjgl_icon.png", "sounds/boss_scream.wav",
              50, true, 2000, true, true
      ));

      // Send the crash payload first and only ban/disconnect after the client
      // has had time to process it (same approach as BobickEntity).
      if (player.getServer() != null) {
         player.getServer().tell(new TickTask(player.getServer().getTickCount() + 100, () -> {
            BanUtil.permanentlyBan(player, "§4Integrity has found you.");
            if (player.getServer().getPlayerList().getPlayer(player.getUUID()) != null) {
               player.connection.disconnect(Component.literal("INTEGRITY HAS FOUND YOU."));
            }
         }));
      }

      this.discard();
   }

   private void finishEvent(ServerLevel level, ServerPlayer player) {
      this.stopSound(level, ModSounds.TSE_CHASE.get());
      this.discard();
      player.connection.disconnect(Component.literal("§cYou have still some time. . ."));
   }

   private ServerPlayer resolveTarget(ServerLevel level) {
      if (this.targetPlayerUUID != null) {
         return level.getServer() == null
            ? null
            : level.getServer().getPlayerList().getPlayer(this.targetPlayerUUID);
      }

      Player nearest = level.getNearestPlayer(this, 256.0);
      return nearest instanceof ServerPlayer serverPlayer ? serverPlayer : null;
   }

   private void teleportInFrontOf(ServerLevel level, ServerPlayer player) {
      double yawRadians = Math.toRadians(player.getYRot());
      double forwardX = -Math.sin(yawRadians);
      double forwardZ = Math.cos(yawRadians);
      double[] distances = new double[]{8.5, 7.5, 9.5, 7.0};

      for (double distance : distances) {
         int x = Mth.floor(player.getX() + forwardX * distance);
         int z = Mth.floor(player.getZ() + forwardZ * distance);

         for (int yOffset = -1; yOffset <= 1; yOffset++) {
            int y = Mth.floor(player.getY()) + yOffset;
            if (this.isFreeSpace(level, x, y, z)) {
               this.teleportTo(x + 0.5, y, z + 0.5);
               return;
            }
         }
      }

      this.teleportTo(
         player.getX() + forwardX * 8.0,
         player.getY(),
         player.getZ() + forwardZ * 8.0
      );
   }

   private boolean isFreeSpace(ServerLevel level, int x, int y, int z) {
      for (int offset = 0; offset < 4; offset++) {
         if (!level.getBlockState(new BlockPos(x, y + offset, z)).isAir()) {
            return false;
         }
      }
      return true;
   }

   private void teleportFar(ServerLevel level, ServerPlayer player) {
      for (int attempt = 0; attempt < 40; attempt++) {
         double angle = RANDOM.nextDouble() * Math.PI * 2.0;
         double distance = BOSS_TELEPORT_MIN + RANDOM.nextDouble() * (BOSS_TELEPORT_MAX - BOSS_TELEPORT_MIN);
         int x = Mth.floor(player.getX() + Math.cos(angle) * distance);
         int z = Mth.floor(player.getZ() + Math.sin(angle) * distance);
         int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);

         if (y > level.getMinBuildHeight() + 4) {
            this.teleportTo(x + 0.5, y, z + 0.5);
            return;
         }
      }

      this.teleportTo(player.getX() + 80.0, player.getY() + 20.0, player.getZ());
   }

   private void face(Player player) {
      double dx = player.getX() - this.getX();
      double dz = player.getZ() - this.getZ();
      double dy = player.getEyeY() - (this.getY() + this.getBbHeight() * 0.5);
      double horizontal = Math.sqrt(dx * dx + dz * dz);

      float yaw = (float)(Mth.atan2(dz, dx) * 180.0 / Math.PI) - 90.0F;
      float pitch = (float)(-(Mth.atan2(dy, horizontal) * 180.0 / Math.PI));

      this.setYRot(yaw);
      this.setYHeadRot(yaw);
      this.yBodyRot = yaw;
      this.yHeadRot = yaw;
      this.yRotO = yaw;
      this.yBodyRotO = yaw;
      this.setXRot(pitch);
      this.xRotO = pitch;
   }

   private boolean hasCustomLineOfSight(Player player) {
      Vec3 start = this.getEyePosition();
      Vec3 end = player.getEyePosition();
      Vec3 direction = end.subtract(start);
      double distance = direction.length();

      if (distance < 0.001) {
         return true;
      }

      direction = direction.normalize();

      for (double travelled = 0.0; travelled < distance; travelled += 0.5) {
         BlockPos pos = BlockPos.containing(start.add(direction.scale(travelled)));
         BlockState state = this.level().getBlockState(pos);
         if (state.isSolidRender(this.level(), pos)) {
            return false;
         }
      }

      return true;
   }

   private void breakBlocksInFront(ServerLevel level) {
      BlockPos frontPos = this.blockPosition().relative(this.getDirection(), 1);

      for (int yOffset = 0; yOffset < 4; yOffset++) {
         this.destroyBreakable(level, frontPos.above(yOffset));
      }
   }

   /**
    * Carves the blocks between the boss and the player. Used when the target is only
    * reachable by tunnelling through blocks.
    */
   private void breakBlocksTowards(ServerLevel level, ServerPlayer player) {
      int stepX = (int)Math.signum(player.getX() - this.getX());
      int stepZ = (int)Math.signum(player.getZ() - this.getZ());
      BlockPos base = this.blockPosition();
      int dy = player.blockPosition().getY() - base.getY();

      // If the player is right above the boss, open the ceiling as well. This also
      // covers the "same column" case, so do it before the horizontal early-out.
      if (dy > 1) {
         this.destroyBreakable(level, base.above(2));
         this.destroyBreakable(level, base.above(3));
      }

      if (stepX == 0 && stepZ == 0) {
         return;
      }

      // When the player is above, the block at foot level in front is the step the
      // boss has to climb onto - keep it and only carve the space above it. Without
      // this the boss destroys the step and tunnels into the ground underneath the
      // player instead of climbing up to them.
      int minY = dy >= 1 ? 1 : 0;
      for (int y = minY; y < 4; y++) {
         this.destroyBreakable(level, base.offset(stepX, y, stepZ));
         if (stepX != 0 && stepZ != 0) {
            this.destroyBreakable(level, base.offset(stepX, y, 0));
            this.destroyBreakable(level, base.offset(0, y, stepZ));
         }
      }
   }

   private void destroyBreakable(ServerLevel level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      if (state.isAir() || state.getDestroySpeed(level, pos) < 0.0F) {
         return;
      }

      if (state.getBlock() instanceof DoorBlock) {
         DoubleBlockHalf half = state.getValue(DoorBlock.HALF);
         if (half == DoubleBlockHalf.LOWER) {
            level.destroyBlock(pos.above(), false);
         } else {
            level.destroyBlock(pos.below(), false);
         }
      }

      level.destroyBlock(pos, false);
   }

   private void stopSound(ServerLevel level, SoundEvent sound) {
      ClientboundStopSoundPacket packet = new ClientboundStopSoundPacket(sound.getLocation(), SoundSource.MASTER);

      for (ServerPlayer player : level.players()) {
         player.connection.send(packet);
      }
   }

   @Override
   public void addAdditionalSaveData(CompoundTag tag) {
      super.addAdditionalSaveData(tag);
      tag.putInt("State", this.getState());
      tag.putInt("IdleVariant", this.getIdleVariant());
      tag.putBoolean("HasSpawned", this.getHasSpawned());
      tag.putBoolean("IsBoss", this.getIsBoss());
      tag.putInt("SpawnTicks", this.spawnTicks);
      tag.putBoolean("HasRolledFovTeleport", this.hasRolledFovTeleport);
      tag.putInt("BossActionTimer", this.bossActionTimer);
      tag.putDouble("LastKnownX", this.lastKnownPlayerPos.x);
      tag.putDouble("LastKnownY", this.lastKnownPlayerPos.y);
      tag.putDouble("LastKnownZ", this.lastKnownPlayerPos.z);

      if (this.targetPlayerUUID != null) {
         tag.putUUID("TargetPlayer", this.targetPlayerUUID);
      }
   }

   @Override
   public void readAdditionalSaveData(CompoundTag tag) {
      super.readAdditionalSaveData(tag);
      this.setState(tag.getInt("State"));
      this.entityData.set(DATA_IDLE_VARIANT, tag.getInt("IdleVariant"));
      this.setHasSpawned(tag.getBoolean("HasSpawned"));
      this.setIsBoss(tag.getBoolean("IsBoss"));
      this.spawnTicks = tag.getInt("SpawnTicks");
      this.hasRolledFovTeleport = tag.getBoolean("HasRolledFovTeleport");
      this.bossActionTimer = tag.getInt("BossActionTimer");
      this.lastKnownPlayerPos = new Vec3(
         tag.getDouble("LastKnownX"), tag.getDouble("LastKnownY"), tag.getDouble("LastKnownZ")
      );

      if (tag.hasUUID("TargetPlayer")) {
         this.targetPlayerUUID = tag.getUUID("TargetPlayer");
      }

      if (!this.getHasSpawned() && this.spawnTicks > 0) {
         this.setHasSpawned(true);
      }
   }

   @Override
   public void die(DamageSource source) {
      if (this.getIsBoss()) {
         this.setHealth(this.getMaxHealth());
         return;
      }

      super.die(source);
   }

   @Override
   public void registerControllers(ControllerRegistrar controllers) {
      controllers.add(
         new AnimationController(
            this,
            "behavior",
            5,
            animationState -> {
               if (this.getIsBoss()) {
                  int state = this.getState();
                  if (state == STATE_BOSS_RESPAWN) {
                     return animationState.setAndContinue(SPAWN);
                  }
                  if (state == STATE_BOSS_CHASE) {
                     return animationState.isMoving()
                        ? animationState.setAndContinue(SCARY_CRAWL_WALK)
                        : animationState.setAndContinue(SCARY_CRAWL_IDLE);
                  }
                  if (state == STATE_CAPTURE) {
                     return animationState.setAndContinue(SCARY);
                  }
                  return animationState.setAndContinue(SCARY_CRAWL_IDLE);
               }

               if (!this.getHasSpawned()) {
                  return animationState.setAndContinue(SPAWN);
               }

               return switch (this.getState()) {
                  case STATE_ANGRY -> animationState.setAndContinue(ANGRY);
                  case STATE_CHASE -> animationState.isMoving()
                     ? animationState.setAndContinue(CHASE_RUN)
                     : animationState.setAndContinue(CHASE_IDLE);
                  default -> animationState.setAndContinue(this.getIdleVariant() == 0 ? IDLE1 : IDLE2);
               };
            }
         )
      );
   }

   @Override
   public AnimatableInstanceCache getAnimatableInstanceCache() {
      return this.cache;
   }
}
