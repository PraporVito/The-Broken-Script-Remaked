package com.praporvito.thebrokenscriptremaked.entity;

import com.praporvito.thebrokenscriptremaked.ModParticles;
import com.praporvito.thebrokenscriptremaked.block.ModBlocks;
import com.praporvito.thebrokenscriptremaked.network.BobickCrashPayload;
import com.praporvito.thebrokenscriptremaked.network.ShowCreditsPayload;
import com.praporvito.thebrokenscriptremaked.sound.ModSounds;
import com.praporvito.thebrokenscriptremaked.util.BanUtil;
import com.praporvito.thebrokenscriptremaked.util.InfestationTentacle;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class IntegrityBossEntity extends AbstractIntegrityEntity {
    public static final int STATE_SPAWN = 10;
    public static final int STATE_SPEECH1 = 11;
    public static final int STATE_TRANSITION = 12;
    public static final int STATE_FLY_1 = 13;
    public static final int STATE_FLY_2 = 14;
    public static final int STATE_WALK_IDLE = 15;
    public static final int STATE_SPEECH2 = 16;
    public static final int STATE_FLY_3 = 17;
    public static final int STATE_SKILL_BASE = 19; // + skill (20, 21, 22)

    private static final Component BOSS_BAR_NAME_P1 = Component.literal("§4I§cn§4t§ce§4g§cr§4i§ct§4y");
    private static final Component BOSS_BAR_NAME_P2 = Component.literal("§5I§dn§5t§de§5g§dr§5i§dt§5y §7— §5The Absolute");
    private static final Component BOSS_BAR_NAME_P3 = Component.literal("§5I§dn§5t§de§5g§dr§5i§dt§5y §7— §5God of Corruption");
    private static final Component BOSS_BAR_NAME_P4 = Component.literal("§4I§cn§4t§ce§4g§cr§4i§ct§4y §7— §4This Isn't Ur World");
    private static final Component BOSS_BAR_NAME_P5 = Component.literal("§7I§fn§7t§fe§7g§fr§7i§ft§7y §7— §fYou Will Become One of Us");
    private static final float MAX_SINGLE_HIT_DAMAGE = 60.0F; // Максимум 30 сердец (60 HP) за один удар

    private final ServerBossEvent bossBar = new ServerBossEvent(BOSS_BAR_NAME_P1, BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
    private final Set<UUID> caughtPlayers = new HashSet<>();
    private final List<InfestationTentacle> activeTentacles = new ArrayList<>();

    private int phaseTimer = 0;
    private int currentPhase = 1;
    private boolean isDying = false;
    private boolean isTransitioning = true;
    private int currentSkill = 0;
    private int skillTimer = 0;
    private int corruptionTimer = 0;
    private int surfaceTentacleTimer = 0;
    private boolean hasSpawnedPit = false;
    private int errParticleTimer = 0;

    private int bossBarFlashTimer = 0;
    private BossEvent.BossBarColor bossBarBaseColor = BossEvent.BossBarColor.RED;
    private BossEvent.BossBarColor lastSyncedColor = null;

    private static final int MAX_ACTIVE_TENTACLES = 12;
    private static final int SKILL1_DURATION = 21;
    private static final int SKILL2_DURATION = 35;
    private static final int SKILL3_DURATION = 60;
    private static final int SKILL1_IMPACT_TICK = 19;
    private static final int SKILL2_IMPACT_START = 18;
    private static final int SKILL2_IMPACT_END = 33;
    private static final int SKILL3_IMPACT_START = 48;
    private static final int SKILL3_IMPACT_END = 54;
    public IntegrityBossEntity(EntityType<? extends AbstractIntegrityEntity> entityType, Level level) {
        super(entityType, level);
        this.bossBar.setDarkenScreen(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 4096.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.35F)
                .add(Attributes.FOLLOW_RANGE, 128.0D)
                .add(Attributes.ATTACK_DAMAGE, 10.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.STEP_HEIGHT, 2.0F);
    }

    @Override
    public boolean isBoss() {
        return true;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (this.isDying) return false;
        if (this.currentPhase == 1 || this.currentPhase == 5 || this.isTransitioning) return true;
        return super.isInvulnerableTo(source);
    }

    @Override
    protected void actuallyHurt(DamageSource source, float damageAmount) {
        if (this.isDying) {
            super.actuallyHurt(source, damageAmount);
            return;
        }

        // Жесткий кап: не больше 30 сердец (60 HP) за один удар
        float clampedDamage = Math.min(damageAmount, MAX_SINGLE_HIT_DAMAGE);

        // Порог ХП для текущей фазы, ниже которого урон не пройдет
        float minHealthForPhase = switch (this.currentPhase) {
            case 2 -> this.getMaxHealth() * 0.60F;
            case 3 -> this.getMaxHealth() * 0.25F;
            case 4 -> 30.0F;
            default -> 1.0F;
        };

        float currentHp = this.getHealth();
        if (currentHp - clampedDamage < minHealthForPhase) {
            float cappedDamage = Math.max(0.0F, currentHp - minHealthForPhase);
            super.actuallyHurt(source, cappedDamage);
            if (this.getHealth() < minHealthForPhase) {
                this.setHealth(minHealthForPhase);
            }
            return;
        }

        super.actuallyHurt(source, clampedDamage);
    }

    @Override
    public void setHealth(float health) {
        if (!this.isDying && this.currentPhase >= 2 && this.currentPhase <= 4) {
            float minHealthForPhase = switch (this.currentPhase) {
                case 2 -> this.getMaxHealth() * 0.60F;
                case 3 -> this.getMaxHealth() * 0.25F;
                case 4 -> 30.0F;
                default -> 1.0F;
            };
            if (health < minHealthForPhase) {
                health = minHealthForPhase;
            }
        }
        super.setHealth(health);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossBar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossBar.removePlayer(player);
    }

    private void setBossBarForPhase(int phase) {
        switch (phase) {
            case 1 -> { this.bossBar.setName(BOSS_BAR_NAME_P1); this.bossBar.setColor(BossEvent.BossBarColor.RED); this.bossBar.setOverlay(BossEvent.BossBarOverlay.PROGRESS); this.bossBarBaseColor = BossEvent.BossBarColor.RED; }
            case 2 -> { this.bossBar.setName(BOSS_BAR_NAME_P2); this.bossBar.setColor(BossEvent.BossBarColor.PURPLE); this.bossBar.setOverlay(BossEvent.BossBarOverlay.PROGRESS); this.bossBarBaseColor = BossEvent.BossBarColor.PURPLE; }
            case 3 -> { this.bossBar.setName(BOSS_BAR_NAME_P3); this.bossBar.setColor(BossEvent.BossBarColor.PURPLE); this.bossBar.setOverlay(BossEvent.BossBarOverlay.PROGRESS); this.bossBarBaseColor = BossEvent.BossBarColor.PURPLE; }
            case 4 -> { this.bossBar.setName(BOSS_BAR_NAME_P4); this.bossBar.setColor(BossEvent.BossBarColor.RED); this.bossBar.setOverlay(BossEvent.BossBarOverlay.NOTCHED_10); this.bossBarBaseColor = BossEvent.BossBarColor.RED; }
            case 5 -> { this.bossBar.setName(BOSS_BAR_NAME_P5); this.bossBar.setColor(BossEvent.BossBarColor.WHITE); this.bossBar.setOverlay(BossEvent.BossBarOverlay.NOTCHED_6); this.bossBarBaseColor = BossEvent.BossBarColor.WHITE; }
        }
        this.lastSyncedColor = null;
        syncBossBarFull();
    }

    private void syncBossBarFull() {
        for (ServerPlayer sp : this.bossBar.getPlayers()) {
            sp.connection.send(ClientboundBossEventPacket.createUpdateNamePacket(this.bossBar));
            sp.connection.send(ClientboundBossEventPacket.createUpdateStylePacket(this.bossBar));
        }
    }

    private void syncBossBarStyle() {
        for (ServerPlayer sp : this.bossBar.getPlayers()) {
            sp.connection.send(ClientboundBossEventPacket.createUpdateStylePacket(this.bossBar));
        }
    }

    private void triggerBossBarFlash(int ticks) {
        this.bossBarFlashTimer = ticks;
    }

    private void updateBossBarVisuals() {
        BossEvent.BossBarColor targetColor = this.bossBarBaseColor;
        if (this.bossBarFlashTimer > 0) {
            this.bossBarFlashTimer--;
            targetColor = ((this.bossBarFlashTimer / 3) % 2 == 0) ? BossEvent.BossBarColor.WHITE : this.bossBarBaseColor;
        } else if (this.currentPhase == 5) {
            long gt = this.level().getGameTime();
            targetColor = (gt % 40 < 20) ? BossEvent.BossBarColor.WHITE : BossEvent.BossBarColor.RED;
        }
        if (this.lastSyncedColor != targetColor) {
            this.bossBar.setColor(targetColor);
            this.lastSyncedColor = targetColor;
            syncBossBarStyle();
        }
    }
    public boolean canUseSkills() {
        return !this.isDying
                && !this.isTransitioning
                && this.currentPhase >= 2
                && this.currentPhase <= 4
                && this.phaseTimer > 100;
    }

    private void switchPhase(int nextPhase, int flashTicks) {
        this.currentPhase = nextPhase;
        this.phaseTimer = 0;
        this.currentSkill = 0;
        this.skillTimer = 0;
        this.errParticleTimer = 0;
        this.isTransitioning = true;
        this.setState(STATE_WALK_IDLE);
        setBossBarForPhase(nextPhase);
        triggerBossBarFlash(flashTicks);
    }

    public void forcePhase(int phase) {
        if (this.level().isClientSide) return;
        stopAllSoundsToAll();
        this.isDying = false;
        this.bossBarFlashTimer = 0;
        switchPhase(phase, 15);

        if (phase == 2) super.setHealth(this.getMaxHealth() * 0.75F);
        else if (phase == 3) super.setHealth(this.getMaxHealth() * 0.55F);
        else if (phase == 4) super.setHealth(this.getMaxHealth() * 0.25F);
        else if (phase == 5) super.setHealth(10.0F);
    }

    public void forceSkill(int skill) {
        if (!canUseSkills()) return;

        this.currentSkill = skill;
        this.skillTimer = 0;
        this.setState(STATE_SKILL_BASE + skill);
        this.getNavigation().stop();
        this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
        triggerBossBarFlash(8);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;

        if (this.currentPhase != 1 && !this.isDying && this.level() instanceof ServerLevel serverLevel) {
            this.errParticleTimer++;
            if (this.errParticleTimer >= 20 + this.random.nextInt(20)) {
                this.errParticleTimer = 0;
                serverLevel.sendParticles(
                        ModParticles.ERR2.get(),
                        this.getX(), this.getY() + (this.getBbHeight() / 2.0), this.getZ(),
                        8, 1.5, 1.5, 1.5, 0.0
                );
            }
        } else {
            this.errParticleTimer = 0;
        }

        if (!activeTentacles.isEmpty()) {
            List<InfestationTentacle> currentTentacles = new ArrayList<>(activeTentacles);
            for (InfestationTentacle tentacle : currentTentacles) {
                tentacle.growAndTick(activeTentacles);
            }
        }

        if (this.horizontalCollision && this.tickCount % 5 == 0) {
            this.breakBlocksInFront();
        }

        if (!this.hasSpawnedPit && this.level() instanceof ServerLevel serverLevel) {
            this.hasSpawnedPit = true;
            generateSpawnPit(serverLevel);
            this.moveTo(this.getX(), this.getY(), this.getZ());
            this.setDeltaMovement(0, 0, 0);
        }

        if (this.level() instanceof ServerLevel serverLevel && !this.isDying) {
            this.surfaceTentacleTimer++;
            if (this.surfaceTentacleTimer >= 400) {
                this.surfaceTentacleTimer = 0;
                spawnUndergroundTentacles(serverLevel);
            }

            this.corruptionTimer++;
            if (this.corruptionTimer >= 400) {
                this.corruptionTimer = 0;
                generateCorruptionPit(serverLevel);
            }
        }

        updateBossBarVisuals();
        this.bossBar.setProgress(this.getHealth() / this.getMaxHealth());

        Player player = this.level().getNearestPlayer(this, 128.0D);
        if (player != null) {
            this.getLookControl().setLookAt(player, 90F, 90F);
            if (player instanceof ServerPlayer sp && sp.isDeadOrDying() && !caughtPlayers.contains(sp.getUUID())) {
                caughtPlayers.add(sp.getUUID());
                executeCrash(sp);
            }
        }

        int state = this.getState();
        this.setNoGravity(state == STATE_FLY_1 || state == STATE_FLY_2 || state == STATE_FLY_3);

        if (this.currentSkill > 0) {
            if (!canUseSkills()) {
                this.currentSkill = 0;
                this.skillTimer = 0;
            } else {
                handleCurrentSkill(player);
            }
        }

        switch (currentPhase) {
            case 1 -> handlePhase1(player);
            case 2 -> handlePhase2(player);
            case 3 -> handlePhase3(player);
            case 4 -> handlePhase4(player);
            case 5 -> handlePhase5(player);
        }
    }
    private void spawnUndergroundTentacles(ServerLevel level) {
        if (activeTentacles.size() >= MAX_ACTIVE_TENTACLES) return;

        for (int i = 0; i < 2; i++) {
            if (activeTentacles.size() >= MAX_ACTIVE_TENTACLES) break;

            double angle = this.random.nextDouble() * Math.PI * 2;
            double dist = 5 + this.random.nextDouble() * 25;
            int tx = (int)(this.getX() + Math.cos(angle) * dist);
            int tz = (int)(this.getZ() + Math.sin(angle) * dist);

            BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(tx, 0, tz));
            boolean growDown = (i % 2 == 1);
            double startY = growDown ? surface.getY() - 20 : surface.getY() - 3;

            Vec3 startPos = new Vec3(tx + 0.5, startY, tz + 0.5);
            Vec3 dir = growDown
                    ? new Vec3((this.random.nextDouble() - 0.5) * 0.3, -1, (this.random.nextDouble() - 0.5) * 0.3).normalize()
                    : new Vec3((this.random.nextDouble() - 0.5) * 0.3, 1, (this.random.nextDouble() - 0.5) * 0.3).normalize();

            activeTentacles.add(new InfestationTentacle(level, startPos, dir, growDown));
        }
    }

    private void breakBlocksInFront() {
        BlockPos center = this.blockPosition();
        for (int dy = 0; dy <= 8; dy++) {
            BlockPos front = center.relative(this.getDirection(), 1).above(dy);
            BlockState state = this.level().getBlockState(front);
            if (!state.isAir() && !state.is(Blocks.BEDROCK) && !state.is(Blocks.BARRIER) && !state.is(ModBlocks.CORRUPTION.get())) {
                if (state.getDestroySpeed(this.level(), front) >= 0) {
                    this.level().destroyBlock(front, false);
                }
            }
        }
    }

    private void generateSpawnPit(ServerLevel level) {
        BlockPos center = this.blockPosition();
        int radius = 4;
        BlockState corruption = ModBlocks.CORRUPTION.get().defaultBlockState();
        int surfaceY = center.getY();

        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (x * x + z * z <= radius * radius + 1) {
                    BlockPos topPos = new BlockPos(center.getX() + x, surfaceY - 1, center.getZ() + z);
                    level.setBlockAndUpdate(topPos, Blocks.BARRIER.defaultBlockState());
                    for (int y = surfaceY - 2; y > level.getMinBuildHeight(); y--) {
                        BlockPos target = new BlockPos(topPos.getX(), y, topPos.getZ());
                        if (level.getBlockState(target).is(Blocks.BEDROCK)) break;
                        if (x * x + z * z > (radius - 1) * (radius - 1)) {
                            level.setBlockAndUpdate(target, corruption);
                        } else {
                            level.setBlockAndUpdate(target, Blocks.AIR.defaultBlockState());
                        }
                    }
                }
            }
        }
    }

    private void generateCorruptionPit(ServerLevel level) {
        double angle = this.random.nextDouble() * Math.PI * 2;
        double distance = 10 + this.random.nextDouble() * 38;
        int targetX = (int)(this.getX() + Math.cos(angle) * distance);
        int targetZ = (int)(this.getZ() + Math.sin(angle) * distance);

        int radius = 3;
        BlockState corruption = ModBlocks.CORRUPTION.get().defaultBlockState();

        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (x * x + z * z <= radius * radius + 1) {
                    BlockPos columnPos = new BlockPos(targetX + x, 0, targetZ + z);
                    int colSurfaceY = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, columnPos).getY();
                    BlockPos topPos = new BlockPos(targetX + x, colSurfaceY - 1, targetZ + z);
                    level.setBlockAndUpdate(topPos, Blocks.BARRIER.defaultBlockState());
                    for (int y = colSurfaceY - 2; y > level.getMinBuildHeight(); y--) {
                        BlockPos target = new BlockPos(topPos.getX(), y, topPos.getZ());
                        if (level.getBlockState(target).is(Blocks.BEDROCK)) break;
                        if (x * x + z * z > (radius - 1) * (radius - 1)) {
                            level.setBlockAndUpdate(target, corruption);
                        } else {
                            level.setBlockAndUpdate(target, Blocks.AIR.defaultBlockState());
                        }
                    }
                }
            }
        }

        if (activeTentacles.size() >= MAX_ACTIVE_TENTACLES) return;

        for (int i = 0; i < 2; i++) {
            if (activeTentacles.size() >= MAX_ACTIVE_TENTACLES) break;

            double rimAngle = this.random.nextDouble() * Math.PI * 2;
            double rimDist = radius + 2;
            int rimX = (int)(targetX + Math.cos(rimAngle) * rimDist);
            int rimZ = (int)(targetZ + Math.sin(rimAngle) * rimDist);

            BlockPos rimSurface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(rimX, 0, rimZ));
            boolean growDown = (i == 1);
            double startY = growDown ? rimSurface.getY() - 5 : rimSurface.getY() - 3;

            Vec3 startPos = new Vec3(rimX + 0.5, startY, rimZ + 0.5);
            Vec3 dir = growDown
                    ? new Vec3((this.random.nextDouble() - 0.5) * 0.3, -1, (this.random.nextDouble() - 0.5) * 0.3).normalize()
                    : new Vec3((this.random.nextDouble() - 0.5) * 0.3, 1, (this.random.nextDouble() - 0.5) * 0.3).normalize();

            activeTentacles.add(new InfestationTentacle(level, startPos, dir, growDown));
        }
    }

    private void handleCurrentSkill(Player player) {
        this.skillTimer++;
        this.getNavigation().stop();
        this.setDeltaMovement(0, this.getDeltaMovement().y, 0);

        if (currentSkill == 1) {
            if (skillTimer == SKILL1_IMPACT_TICK && player != null && player.isAlive()) {
                player.setDeltaMovement(0, 2.0, 0);
                player.hurtMarked = true;
            }
            if (skillTimer >= SKILL1_DURATION) {
                currentSkill = 0;
                this.setState(STATE_WALK_IDLE);
            }
        } else if (currentSkill == 2) {
            if (skillTimer >= SKILL2_IMPACT_START && skillTimer <= SKILL2_IMPACT_END && player != null) {
                strikeLightningNear(player);
            }
            if (skillTimer >= SKILL2_DURATION) {
                currentSkill = 0;
                this.setState(STATE_WALK_IDLE);
            }
        } else if (currentSkill == 3) {
            if (skillTimer >= SKILL3_IMPACT_START && skillTimer <= SKILL3_IMPACT_END && player != null && player.isAlive()) {
                shootVizarHead(player);
            }
            if (skillTimer >= SKILL3_DURATION) {
                currentSkill = 0;
                this.setState(STATE_WALK_IDLE);
            }
        }
    }
    private void handlePhase1(Player player) {
        phaseTimer++;
        this.isTransitioning = true;

        if (phaseTimer == 1) {
            this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.35F);
            if (this.level() instanceof ServerLevel serverLevel) {
                serverLevel.getServer().getPlayerList().broadcastSystemMessage(Component.literal("§e[Server] Made Integrity a server operator"), false);
            }
        }
        if (phaseTimer < 410) {
            this.getNavigation().stop();
            this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
        }

        if (phaseTimer == 1) { this.setState(STATE_SPAWN); playSoundToAll(ModSounds.BOSS_INTRO.get()); sendSubtitle("Want to know what ha-a-a-a-a-appened to them?"); }
        else if (phaseTimer == 50) { this.setState(STATE_SPEECH1); }
        else if (phaseTimer == 64) { sendSubtitle("Well"); }
        else if (phaseTimer == 84) { sendSubtitle("It wasn't th-th-th-th-th-th-their fault"); }
        else if (phaseTimer == 132) { sendSubtitle("They did nothing wro-o-o-o-o---"); }
        else if (phaseTimer == 176) { sendSubtitle("I made them like this because I wanted to"); }
        else if (phaseTimer == 220) { this.setState(STATE_SPEECH2); }
        else if (phaseTimer == 252) { sendSubtitle("They had no ti-i-i-i-i-ime to even react"); }
        else if (phaseTimer == 310) { sendSubtitle("They were just like you"); }
        else if (phaseTimer == 340) { sendSubtitle("Wandering around some cave until t-t-t-they fought me"); }
        else if (phaseTimer == 390) { this.setState(STATE_TRANSITION); }
        else if (phaseTimer == 410) { this.setState(STATE_FLY_1); }
        else if (phaseTimer == 426) { sendSubtitle("And I ended it quickly"); }
        else if (phaseTimer == 480) { this.setState(STATE_FLY_3); playSoundToAll(ModSounds.BOSS_P1.get()); }
        else if (phaseTimer == 1440) { this.setState(STATE_FLY_2); playSoundToAll(ModSounds.BOSS_P1_BRIDGE.get()); }
        else if (phaseTimer >= 1500) {
            switchPhase(2, 20);
            return;
        }

        if (phaseTimer >= 480 && phaseTimer < 1440) {
            this.setDeltaMovement(0, 0, 0);
            if (player != null && player.isAlive()) {
                if (this.level() instanceof ServerLevel serverLevel && phaseTimer % 200 == 0) {
                    serverLevel.setWeatherParameters(0, 1200, true, true);
                }
                if (phaseTimer % 40 == 0) shootVizarHead(player);
                if (phaseTimer % 40 == 20) strikeLightningNear(player);
            }
        }
    }

    private void handlePhase2(Player player) {
        phaseTimer++;
        // Первые 100 тиков фазы считаются переходом: скиллы заблокированы, босс неуязвим
        this.isTransitioning = phaseTimer <= 100;

        if (phaseTimer == 1) {
            this.setState(STATE_WALK_IDLE);
            stopAllSoundsToAll();
            playSoundToAll(ModSounds.BOSS_P2.get());
            this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.50F);
            triggerBossBarFlash(10);
        }
        if (phaseTimer > 1 && phaseTimer % 960 == 0) {
            playSoundToAll(ModSounds.BOSS_P2.get());
        }

        if (this.currentSkill == 0 && !this.isTransitioning) {
            if (player != null && player.isAlive()) {
                this.getNavigation().moveTo(player, 1.0D);
                if (this.distanceTo(player) <= 4.0D && phaseTimer % 20 == 0) {
                    player.hurt(this.damageSources().mobAttack(this), 10.0F);
                }
                if (phaseTimer % 40 == 0) strikeLightningNear(player);
            }
            if (canUseSkills() && phaseTimer % 100 == 0) {
                this.currentSkill = 1;
                this.skillTimer = 0;
                this.setState(STATE_SKILL_BASE + 1);
                triggerBossBarFlash(8);
            }
        } else if (this.isTransitioning) {
            this.getNavigation().stop();
            this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
        }

        if (this.getHealth() <= this.getMaxHealth() * 0.60F) {
            this.getNavigation().stop();
            this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
            this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0F);
            switchPhase(3, 25);
        }
    }

    private void handlePhase3(Player player) {
        phaseTimer++;
        // В 3-й фазе речь и переход идут первые 1020 тиков — в это время скиллы строго запрещены
        this.isTransitioning = phaseTimer <= 1020;

        if (this.currentSkill == 0) {
            this.getNavigation().stop();
            this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
        }

        if (this.level() instanceof ServerLevel serverLevel && phaseTimer % 100 == 0) {
            BlockPos center = this.blockPosition();
            float hpRatio = this.getHealth() / this.getMaxHealth();
            int radius = 5 + (int)((1.0f - hpRatio) * 20.0f);

            if (activeTentacles.size() < MAX_ACTIVE_TENTACLES) {
                boolean growDown = (phaseTimer / 100) % 2 == 1;
                double angle = this.random.nextDouble() * Math.PI * 2;
                double yOffset = growDown ? -3 : 3;
                Vec3 startPos = new Vec3(
                        center.getX() + Math.cos(angle) * radius,
                        center.getY() + yOffset,
                        center.getZ() + Math.sin(angle) * radius
                );
                Vec3 dir = growDown
                        ? new Vec3(startPos.x - center.getX(), -1, startPos.z - center.getZ()).normalize()
                        : new Vec3(startPos.x - center.getX(), 1, startPos.z - center.getZ()).normalize();
                activeTentacles.add(new InfestationTentacle(serverLevel, startPos, dir, growDown));
            }

            for (int x = -radius; x <= radius; x++) {
                for (int y = -radius; y <= radius; y++) {
                    for (int z = -radius; z <= radius; z++) {
                        if (x * x + y * y + z * z <= radius * radius) {
                            BlockPos pos = center.offset(x, y, z);
                            if (this.random.nextFloat() < 0.3f) {
                                BlockState state = serverLevel.getBlockState(pos);
                                if (!state.isAir() && !state.is(Blocks.BEDROCK) && !state.is(Blocks.BARRIER) && state.getDestroySpeed(serverLevel, pos) >= 0) {
                                    serverLevel.setBlockAndUpdate(pos, ModBlocks.CORRUPTION.get().defaultBlockState());
                                }
                            }
                        }
                    }
                }
            }
        }

        if (phaseTimer == 1) { stopAllSoundsToAll(); playSoundToAll(ModSounds.BOSS_P2_BRIDGE.get()); sendSubtitle("You know you can't win"); }
        else if (phaseTimer == 64) { sendSubtitle("You won't save them"); }
        else if (phaseTimer == 120) { sendSubtitle("So why are you still trying?"); }
        else if (phaseTimer == 238) { sendSubtitle("I am the god of this world"); }
        else if (phaseTimer == 290) { sendSubtitle("A-A-A-A-And you really think you can defeat m-m-m-m-me?"); }
        else if (phaseTimer == 358) { sendSubtitle("You're just going to suffer the same fate as the rest of the-e-em-m-m-m"); }
        else if (phaseTimer == 958) { sendSubtitle("Make this easy for me and give u-u-u-u---"); }

        if (phaseTimer == 1020 || (phaseTimer > 1020 && (phaseTimer - 1020) % 480 == 0)) {
            playSoundToAll(ModSounds.BOSS_P3_1.get());
        }

        if (this.currentSkill == 0 && canUseSkills() && phaseTimer % 140 == 0) {
            this.currentSkill = 1 + this.random.nextInt(2);
            this.skillTimer = 0;
            this.setState(STATE_SKILL_BASE + this.currentSkill);
            triggerBossBarFlash(8);
        }

        if (this.getHealth() <= this.getMaxHealth() * 0.25F) {
            switchPhase(4, 30);
        }
    }
    private void handlePhase4(Player player) {
        phaseTimer++;
        // Первые 100 тиков 4-й фазы — переход/бридж, скиллы заблокированы
        this.isTransitioning = phaseTimer <= 100;

        if (phaseTimer == 1) {
            stopAllSoundsToAll();
            playSoundToAll(ModSounds.BOSS_P3_1_BRIDGE.get());
            this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.50F);
            triggerBossBarFlash(15);
        }
        if (phaseTimer == 14 || (phaseTimer > 14 && (phaseTimer - 14) % 460 == 0)) {
            playSoundToAll(ModSounds.BOSS_P3_2.get());
        }

        if (this.currentSkill == 0 && !this.isTransitioning) {
            if (player != null && player.isAlive()) {
                this.getNavigation().moveTo(player, 1.0D);
                if (this.distanceTo(player) <= 4.0D && phaseTimer % 20 == 0) {
                    player.hurt(this.damageSources().mobAttack(this), 10.0F);
                }
                if (phaseTimer % 40 == 0) strikeLightningNear(player);
            }
            if (canUseSkills() && phaseTimer % 120 == 0) {
                this.currentSkill = 1 + this.random.nextInt(3);
                this.skillTimer = 0;
                this.setState(STATE_SKILL_BASE + this.currentSkill);
                triggerBossBarFlash(6);
            }
        } else if (this.isTransitioning) {
            this.getNavigation().stop();
            this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
        }

        if (this.getHealth() <= 30.0F) {
            switchPhase(5, 50);
        }
    }

    private void handlePhase5(Player player) {
        phaseTimer++;
        this.isTransitioning = true;
        this.getNavigation().stop();
        this.setDeltaMovement(0, this.getDeltaMovement().y, 0);

        if (phaseTimer == 1) {
            stopAllSoundsToAll();
            playSoundToAll(ModSounds.BOSS_END.get());
            this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0F);
            sendSubtitle("You sa-sa-saved n-n-n-n-n-n-n-n-n-no-o-o-o-o-o-o-o-o-o one, Farew-w-well");
        }
        if (phaseTimer >= 160 && !this.isDying) {
            if (this.level() instanceof ServerLevel serverLevel) {
                for (ServerPlayer sp : serverLevel.players()) {
                    if (sp.distanceTo(this) <= 128.0) {
                        PacketDistributor.sendToPlayer(sp, new ShowCreditsPayload());
                    }
                }
            }

            this.isDying = true;
            this.hurt(this.damageSources().genericKill(), Float.MAX_VALUE);
        }
    }

    private void sendSubtitle(String text) {
        if (this.level() instanceof ServerLevel serverLevel) {
            Component msg = Component.literal("§8[§4Integrity§8] §7§o" + text);
            serverLevel.getServer().getPlayerList().broadcastSystemMessage(msg, false);
        }
    }

    private void playSoundToAll(SoundEvent sound) {
        if (sound == null) return;
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, this.blockPosition(), sound, SoundSource.MASTER, 100.0F, 1.0F);
        }
    }

    private void stopAllSoundsToAll() {
        if (this.level() instanceof ServerLevel serverLevel) {
            ClientboundStopSoundPacket stopAll = new ClientboundStopSoundPacket(null, null);
            ClientboundStopSoundPacket stopMaster = new ClientboundStopSoundPacket(null, SoundSource.MASTER);
            ClientboundStopSoundPacket stopMusic = new ClientboundStopSoundPacket(null, SoundSource.MUSIC);
            for (ServerPlayer player : serverLevel.players()) {
                player.connection.send(stopAll);
                player.connection.send(stopMaster);
                player.connection.send(stopMusic);
            }
        }
    }

    private void shootVizarHead(Player player) {
        double offsetX = (this.random.nextDouble() - 0.5) * 10.0;
        double offsetZ = (this.random.nextDouble() - 0.5) * 10.0;
        double offsetY = this.getBbHeight() + 7.0 + (this.random.nextDouble() * 2.0);
        Vec3 spawnPos = new Vec3(this.getX() + offsetX, this.getY() + offsetY, this.getZ() + offsetZ);
        WitherSkull skull = new WitherSkull(this.level(), this, new Vec3(0, 0, 0));
        skull.setPos(spawnPos.x, spawnPos.y, spawnPos.z);
        Vec3 dir = player.getEyePosition().subtract(spawnPos).normalize();
        skull.shoot(dir.x, dir.y, dir.z, 1.5F, 0.0F);
        this.level().addFreshEntity(skull);
    }

    private void strikeLightningNear(Player player) {
        if (this.level() instanceof ServerLevel serverLevel) {
            double angle = this.random.nextDouble() * Math.PI * 2;
            double radius = 3.0 + this.random.nextDouble() * 5.0;
            int offsetX = (int)(Math.cos(angle) * radius);
            int offsetZ = (int)(Math.sin(angle) * radius);
            BlockPos target = player.blockPosition().offset(offsetX, 0, offsetZ);
            BlockPos surfacePos = serverLevel.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, target);
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(serverLevel);
            if (bolt != null) {
                bolt.moveTo(Vec3.atBottomCenterOf(surfacePos));
                bolt.setVisualOnly(true);
                serverLevel.addFreshEntity(bolt);
            }
        }
    }

    private void executeCrash(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new BobickCrashPayload(
                "Spectrum 12",
                "It wasn't their fault. They did nothing wrong.\nI brought them home, deep down under the bedrock.\n\nYour hope won't save you this time.\nYou will become one of us.",
                "textures/gui/lwjgl_icon.png", "sounds/boss_scream.wav", 50, true, 3500, true, true
        ));
        if (player.getServer() != null) {
            player.getServer().tell(new TickTask(player.getServer().getTickCount() + 100, () -> {
                BanUtil.permanentlyBan(player, "§4You will become one of us.");
                if (player.getServer().getPlayerList().getPlayer(player.getUUID()) != null) {
                    player.connection.disconnect(Component.literal("You will become one of us."));
                }
            }));
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("CurrentPhase", this.currentPhase);
        tag.putInt("PhaseTimer", this.phaseTimer);
        tag.putBoolean("HasSpawnedPit", this.hasSpawnedPit);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.currentPhase = tag.getInt("CurrentPhase");
        if (this.currentPhase <= 0) this.currentPhase = 1;
        this.phaseTimer = tag.getInt("PhaseTimer");
        this.hasSpawnedPit = tag.getBoolean("HasSpawnedPit");

        setBossBarForPhase(this.currentPhase);

        if (this.currentPhase == 1) {
            if (this.phaseTimer <= 50) this.setState(STATE_SPAWN);
            else if (this.phaseTimer <= 220) this.setState(STATE_SPEECH1);
            else if (this.phaseTimer <= 390) this.setState(STATE_SPEECH2);
            else if (this.phaseTimer <= 410) this.setState(STATE_TRANSITION);
            else if (this.phaseTimer <= 480) this.setState(STATE_FLY_1);
            else if (this.phaseTimer <= 1440) this.setState(STATE_FLY_3);
            else this.setState(STATE_FLY_2);
        } else {
            this.setState(STATE_WALK_IDLE);
        }
    }
}
