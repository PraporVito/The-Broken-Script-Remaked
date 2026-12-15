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
    // Each skill state is held until the animation has fully played. The extra
    // 6 ticks cover GeckoLib's 5-tick controller transition plus one tick of
    // state-sync delay, so the final keyframe is never skipped.
    private static final int SKILL_END_BUFFER = 6;
    private static final int SKILL1_DURATION = 21 + SKILL_END_BUFFER;
    private static final int SKILL2_DURATION = 35 + SKILL_END_BUFFER;
    private static final int SKILL3_DURATION = 60 + SKILL_END_BUFFER;
    private static final int SKILL1_IMPACT_TICK = 19;
    private static final int SKILL2_IMPACT_START = 18;
    private static final int SKILL2_IMPACT_END = 33;
    private static final int SKILL3_IMPACT_START = 48;
    private static final int SKILL3_IMPACT_END = 54;

    // ─── Boss fight audio timeline ───────────────────────────────────────────
    // Every cue below is taken from the actual OGG tracks (20 ticks = 1 second).
    // Phase 1 is a scripted intro cutscene (invulnerable, boss keeps full HP).
    // Phases 2-4 play a short transition and then LOOP their track until the
    // player drops the boss below that phase's HP threshold. The outro (phase 5)
    // plays once and rolls the credits when it ends.
    private static final int TRANSITION_1 = ticks(2.224);      // 44 ticks
    private static final int TRANSITION_2 = ticks(1.562);      // 31 ticks
    private static final int TRANSITION_3 = ticks(0.840);      // 17 ticks
    private static final int TRANSITION_4 = ticks(3.156);      // 63 ticks
    private static final int INTRO_END = ticks(59.31);         // 1186 ticks
    private static final int PHASE1_END = ticks(42.13);        // 843 ticks
    private static final int PHASE2_END = ticks(42.52);        // 850 ticks
    private static final int PHASE3_END = ticks(44.98);        // 900 ticks
    private static final int PHASE4_END = ticks(47.48);        // 950 ticks
    private static final int OUTRO_END = ticks(31.22);         // 624 ticks

    // Absolute tick (inside the current phase) on which the phase music starts.
    private static final int PHASE1_MUSIC_AT = INTRO_END + TRANSITION_1; // 1230
    private static final int PHASE2_MUSIC_AT = TRANSITION_2 + 1;         // 32
    private static final int PHASE3_MUSIC_AT = TRANSITION_3 + 1;         // 18
    private static final int PHASE4_MUSIC_AT = TRANSITION_4 + 1;         // 64

    // Phase 1 is scripted (intro cutscene) and ends when its track ends.
    private static final int PHASE1_TOTAL = PHASE1_MUSIC_AT + PHASE1_END;    // 2073

    // Phases 2-4 loop their track until the player pushes the health below the
    // phase threshold, so each cue only fires on the first pass of the track.
    // Values were verified against the actual audio (Audacity/whisper word onsets).
    private static final int[] PHASE1_CUES = {ticks(6.8), ticks(30.5)};      // 136, 610
    private static final int[] PHASE2_CUES = {ticks(5.0), ticks(26.5)};      // 100, 530  ("I AM A GOD..." 5.02s, "AND YOU..." 26.52s)
    private static final int[] PHASE3_CUES = {ticks(7.5), ticks(35.8)};      // 150, 716
    private static final int[] PHASE4_CUES = {ticks(8.3)};                   // 166

    // Health thresholds (fraction of max HP) that advance the fight.
    private static final float PHASE2_THRESHOLD = 0.60F;
    private static final float PHASE3_THRESHOLD = 0.25F;
    private static final float PHASE4_THRESHOLD = 30.0F;

    // 00_INTRO.ogg — "Want to know what happened to them?" (59.31s).
    private static final int[] INTRO_CUES = {
            ticks(0.8), ticks(3.4), ticks(6.0), ticks(8.0), ticks(13.0),
            ticks(15.89), ticks(21.5), ticks(27.13), ticks(30.0),
            ticks(37.3), ticks(41.8), ticks(45.5), ticks(47.8), ticks(49.0), ticks(49.65)
    };
    private static final Component[] INTRO_LINES = {
            cue("Want to know what happened to them?"),
            cue("Well, it wasn't their fault."),
            cue("They did nothing wrong."),
            cue("I made them like this because I wanted to."),
            cue("They didn't even have time to react."),
            cue("Wandering around until I found them, and I ended it quickly."),
            cue("I brought them home, deep down under the bedrock."),
            cue("They never got the chance to see it."),
            cue("Their curiosity was their downfall, and yours will be just the same."),
            cue("I'll bring you home just like I did the others."),
            cue("Your hope won't save you this time."),
            cue("Their prayers meant nothing."),
            Component.literal("§c§oAnd neither."),
            Component.literal("§4§lWill."),
            Component.literal("§4§lY§c§lO§4§lU§c§lR§4§lS§c§l-§4§lS§c§l-§4§lS§c§l.")
    };

    // 09_OUTRO.ogg — the victory speech (31.22s).
    private static final int[] OUTRO_CUES = {ticks(0.8), ticks(9.1), ticks(15.5)}; // 16, 182, 310

    private static int ticks(double seconds) {
        return (int) Math.round(seconds * 20.0D);
    }

    private static Component cue(String text) {
        return Component.literal("§7§o" + text);
    }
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
                && this.currentPhase <= 4;
    }

    private void switchPhase(int nextPhase, int flashTicks) {
        this.currentPhase = nextPhase;
        this.phaseTimer = 0;
        this.currentSkill = 0;
        this.skillTimer = 0;
        this.errParticleTimer = 0;
        this.isTransitioning = true;
        this.setState(STATE_WALK_IDLE);
        // Health is intentionally NOT touched here. Phases 2-4 are driven by the
        // player's damage: the boss keeps whatever HP it has and the bar simply
        // continues where it was. Phase 1 (intro) is invulnerable, so the boss
        // enters phase 2 at full HP.
        setBossBarForPhase(nextPhase);
        triggerBossBarFlash(flashTicks);
    }

    public void forcePhase(int phase) {
        if (this.level().isClientSide) return;
        stopAllBossTracks();
        this.isDying = false;
        this.bossBarFlashTimer = 0;
        switchPhase(phase, 15);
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
            this.setState(STATE_SPAWN);
            playTrackToAll(ModSounds.BOSS_INTRO.get());
        }

        // The intro is a cutscene: the boss holds still until the battle track starts.
        if (phaseTimer <= PHASE1_MUSIC_AT) {
            this.getNavigation().stop();
            this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
        }

        // 00_INTRO.ogg lines, fired at the exact timestamps of the track.
        int introTick = phaseTimer - 1;
        for (int i = 0; i < INTRO_CUES.length; i++) {
            if (introTick == INTRO_CUES[i]) {
                sendSubtitle(INTRO_LINES[i]);
                if (i == INTRO_CUES.length - 1) {
                    strikeLightningAtBoss();
                }
            }
        }

        if (phaseTimer == ticks(3.0)) this.setState(STATE_SPEECH1);
        if (phaseTimer == ticks(15.89)) this.setState(STATE_SPEECH2);
        if (phaseTimer == INTRO_END) {
            stopTrackForAll(ModSounds.BOSS_INTRO.get());
            this.setState(STATE_TRANSITION);
            playTrackToAll(ModSounds.BOSS_TRANSITION_1.get());
        }
        if (phaseTimer == PHASE1_MUSIC_AT) {
            stopTrackForAll(ModSounds.BOSS_TRANSITION_1.get());
            this.setState(STATE_FLY_3);
            playTrackToAll(ModSounds.BOSS_PHASE_1.get());
        }

        if (phaseTimer > PHASE1_MUSIC_AT) {
            int t = phaseTimer - PHASE1_MUSIC_AT;
            if (t == PHASE1_CUES[0]) sendSubtitle("YOU CANNOT ESCAPE THE VOID.");
            if (t == PHASE1_CUES[1]) sendSubtitle("WELL-L.");

            this.setDeltaMovement(0, 0, 0);
            if (player != null && player.isAlive()) {
                if (this.level() instanceof ServerLevel serverLevel && t % 200 == 0) {
                    serverLevel.setWeatherParameters(0, 1200, true, true);
                }
                if (t > 0 && t % 40 == 0) shootVizarHead(player);
                if (t % 40 == 20) strikeLightningNear(player);
            }
        }

        if (phaseTimer >= PHASE1_TOTAL) {
            switchPhase(2, 20);
        }
    }

    private void handlePhase2(Player player) {
        phaseTimer++;
        // 03_TRANSITION_2.ogg (1.56s) plays first, then 04_PHASE_2.ogg starts.
        this.isTransitioning = phaseTimer <= TRANSITION_2;

        if (phaseTimer == 1) {
            stopTrackForAll(ModSounds.BOSS_PHASE_1.get());
            this.setState(STATE_WALK_IDLE);
            this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0F);
            playTrackToAll(ModSounds.BOSS_TRANSITION_2.get());
            triggerBossBarFlash(10);
        }
        if (phaseTimer == PHASE2_MUSIC_AT) {
            stopTrackForAll(ModSounds.BOSS_TRANSITION_2.get());
            this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.50F);
            playTrackToAll(ModSounds.BOSS_PHASE_2.get());
            this.isTransitioning = false;
        }

        int t = phaseTimer - PHASE2_MUSIC_AT;

        // 04_PHASE_2.ogg loops until the player pushes the boss below 60% HP.
        if (t > 0 && t % PHASE2_END == 0) {
            playTrackToAll(ModSounds.BOSS_PHASE_2.get());
        }

        if (t == PHASE2_CUES[0]) sendSubtitle("I AM A GOD OF THIS WORLD!");
        if (t == PHASE2_CUES[1]) sendSubtitle("AND YOU REALLY THINK YOU CAN DEFEAT ME?");

        if (this.currentSkill == 0 && !this.isTransitioning) {
            if (player != null && player.isAlive()) {
                this.getNavigation().moveTo(player, 1.0D);
                if (this.distanceTo(player) <= 4.0D && phaseTimer % 20 == 0) {
                    player.hurt(this.damageSources().mobAttack(this), 10.0F);
                }
                if (t > 0 && t % 40 == 0) strikeLightningNear(player);
            }
            if (canUseSkills() && t > 0 && t % 100 == 0) {
                this.currentSkill = 1;
                this.skillTimer = 0;
                this.setState(STATE_SKILL_BASE + 1);
                triggerBossBarFlash(8);
            }
        } else if (this.isTransitioning) {
            this.getNavigation().stop();
            this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
        }

        // HP threshold, not the timer, advances the fight.
        if (this.getHealth() <= this.getMaxHealth() * PHASE2_THRESHOLD) {
            this.getNavigation().stop();
            this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
            switchPhase(3, 25);
        }
    }

    private void handlePhase3(Player player) {
        phaseTimer++;
        // 05_TRANSITION_3.ogg (0.84s) then 06_PHASE_3.ogg.
        this.isTransitioning = phaseTimer <= TRANSITION_3;

        if (phaseTimer == 1) {
            stopTrackForAll(ModSounds.BOSS_PHASE_2.get());
            this.setState(STATE_WALK_IDLE);
            this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0F);
            playTrackToAll(ModSounds.BOSS_TRANSITION_3.get());
            triggerBossBarFlash(15);
        }
        if (phaseTimer == PHASE3_MUSIC_AT) {
            stopTrackForAll(ModSounds.BOSS_TRANSITION_3.get());
            this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.55F);
            playTrackToAll(ModSounds.BOSS_PHASE_3.get());
            this.isTransitioning = false;
        }

        int t = phaseTimer - PHASE3_MUSIC_AT;

        // 06_PHASE_3.ogg loops until the player pushes the boss below 25% HP.
        if (t > 0 && t % PHASE3_END == 0) {
            playTrackToAll(ModSounds.BOSS_PHASE_3.get());
        }

        if (t == PHASE3_CUES[0]) sendSubtitle("BECOME ONE OF US. SYSTEM ERROR.");
        if (t == PHASE3_CUES[1]) sendSubtitle("SYSTEM FAILURE. WELL.");

        if (this.currentSkill == 0) {
            this.getNavigation().stop();
            this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
        }

        // Corruption spreads once per second of the phase 3 track.
        if (this.level() instanceof ServerLevel serverLevel && t > 0 && t % 100 == 0) {
            BlockPos center = this.blockPosition();
            float hpRatio = this.getHealth() / this.getMaxHealth();
            int radius = 5 + (int)((1.0f - hpRatio) * 20.0f);

            if (activeTentacles.size() < MAX_ACTIVE_TENTACLES) {
                boolean growDown = (t / 100) % 2 == 1;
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

        if (this.currentSkill == 0 && canUseSkills() && t > 0 && t % 140 == 0) {
            this.currentSkill = 1 + this.random.nextInt(2);
            this.skillTimer = 0;
            this.setState(STATE_SKILL_BASE + this.currentSkill);
            triggerBossBarFlash(8);
        }

        // HP threshold, not the timer, advances the fight.
        if (this.getHealth() <= this.getMaxHealth() * PHASE3_THRESHOLD) {
            this.getNavigation().stop();
            this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
            switchPhase(4, 30);
        }
    }
    private void handlePhase4(Player player) {
        phaseTimer++;
        // 07_TRANSITION_4.ogg (3.16s) then 08_PHASE_4.ogg.
        this.isTransitioning = phaseTimer <= TRANSITION_4;

        if (phaseTimer == 1) {
            stopTrackForAll(ModSounds.BOSS_PHASE_3.get());
            this.setState(STATE_WALK_IDLE);
            this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0F);
            playTrackToAll(ModSounds.BOSS_TRANSITION_4.get());
            triggerBossBarFlash(15);
        }
        if (phaseTimer == PHASE4_MUSIC_AT) {
            stopTrackForAll(ModSounds.BOSS_TRANSITION_4.get());
            this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.55F);
            playTrackToAll(ModSounds.BOSS_PHASE_4.get());
            this.isTransitioning = false;
        }

        int t = phaseTimer - PHASE4_MUSIC_AT;

        // 08_PHASE_4.ogg loops until the player pushes the boss down to 30 HP.
        if (t > 0 && t % PHASE4_END == 0) {
            playTrackToAll(ModSounds.BOSS_PHASE_4.get());
        }

        if (t == PHASE4_CUES[0]) sendSubtitle("I AM A GOD OF THIS WORLD! IT ENDS HERE.");

        if (this.currentSkill == 0 && !this.isTransitioning) {
            if (player != null && player.isAlive()) {
                this.getNavigation().moveTo(player, 1.0D);
                if (this.distanceTo(player) <= 4.0D && phaseTimer % 20 == 0) {
                    player.hurt(this.damageSources().mobAttack(this), 10.0F);
                }
                if (t > 0 && t % 40 == 0) strikeLightningNear(player);
            }
            if (canUseSkills() && t > 0 && t % 120 == 0) {
                this.currentSkill = 1 + this.random.nextInt(3);
                this.skillTimer = 0;
                this.setState(STATE_SKILL_BASE + this.currentSkill);
                triggerBossBarFlash(6);
            }
        } else if (this.isTransitioning) {
            this.getNavigation().stop();
            this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
        }

        // HP threshold, not the timer, advances the fight.
        if (this.getHealth() <= PHASE4_THRESHOLD) {
            this.getNavigation().stop();
            this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
            switchPhase(5, 50);
        }
    }

    private void handlePhase5(Player player) {
        phaseTimer++;
        this.isTransitioning = true;
        this.getNavigation().stop();
        this.setDeltaMovement(0, this.getDeltaMovement().y, 0);

        if (phaseTimer == 1) {
            stopTrackForAll(ModSounds.BOSS_PHASE_4.get());
            this.setState(STATE_WALK_IDLE);
            this.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0F);
            playTrackToAll(ModSounds.BOSS_OUTRO.get());
            triggerBossBarFlash(40);
        }

        int t = phaseTimer - 1;
        if (t == OUTRO_CUES[0]) sendSubtitle("You can leave right now... but in the end we will all be here again.");
        if (t == OUTRO_CUES[1]) sendSubtitle("You are not the first and you will not be the last.");
        if (t == OUTRO_CUES[2]) sendSubtitle(Component.literal("§4§l§oYou saved no one, Farewell-l-l-l-l. . ."));

        if (phaseTimer >= OUTRO_END && !this.isDying) {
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
        sendSubtitle(cue(text));
    }

    private void sendSubtitle(Component text) {
        if (this.level() instanceof ServerLevel serverLevel) {
            Component msg = Component.literal("§8[§4Integrity§8] ").append(text);
            serverLevel.getServer().getPlayerList().broadcastSystemMessage(msg, false);
        }
    }

    /**
     * Plays a boss track for every player near the fight. Notify packets are used
     * instead of a positional level sound, so the track never fades out when the
     * player runs away from the boss - the dialogue has to stay in sync.
     */
    private void playTrackToAll(SoundEvent sound) {
        if (sound == null || !(this.level() instanceof ServerLevel serverLevel)) return;
        for (ServerPlayer player : serverLevel.players()) {
            if (player.distanceToSqr(this) <= 128.0D * 128.0D) {
                player.playNotifySound(sound, SoundSource.MASTER, 1.0F, 1.0F);
            }
        }
    }

    private void stopTrackForAll(SoundEvent sound) {
        if (sound == null || !(this.level() instanceof ServerLevel serverLevel)) return;
        ClientboundStopSoundPacket packet = new ClientboundStopSoundPacket(sound.getLocation(), SoundSource.MASTER);
        for (ServerPlayer player : serverLevel.players()) {
            if (player.distanceToSqr(this) <= 128.0D * 128.0D) {
                player.connection.send(packet);
            }
        }
    }

    private void stopAllBossTracks() {
        stopTrackForAll(ModSounds.BOSS_INTRO.get());
        stopTrackForAll(ModSounds.BOSS_TRANSITION_1.get());
        stopTrackForAll(ModSounds.BOSS_PHASE_1.get());
        stopTrackForAll(ModSounds.BOSS_TRANSITION_2.get());
        stopTrackForAll(ModSounds.BOSS_PHASE_2.get());
        stopTrackForAll(ModSounds.BOSS_TRANSITION_3.get());
        stopTrackForAll(ModSounds.BOSS_PHASE_3.get());
        stopTrackForAll(ModSounds.BOSS_TRANSITION_4.get());
        stopTrackForAll(ModSounds.BOSS_PHASE_4.get());
        stopTrackForAll(ModSounds.BOSS_OUTRO.get());
    }

    private void strikeLightningAtBoss() {
        if (this.level() instanceof ServerLevel serverLevel) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(serverLevel);
            if (bolt != null) {
                bolt.moveTo(this.getX(), this.getY(), this.getZ());
                bolt.setVisualOnly(true);
                serverLevel.addFreshEntity(bolt);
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
    public void die(DamageSource source) {
        if (!this.level().isClientSide) {
            stopAllBossTracks();
        }
        super.die(source);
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

        // Music instances are not saved. If the world is reloaded mid-fight, restart
        // the phase's transition + track so the looped music and cues come back.
        if (this.currentPhase >= 2 && this.currentPhase <= 4) {
            this.phaseTimer = 0;
        }

        setBossBarForPhase(this.currentPhase);

        if (this.currentPhase == 1) {
            if (this.phaseTimer <= ticks(3.0)) this.setState(STATE_SPAWN);
            else if (this.phaseTimer <= ticks(15.89)) this.setState(STATE_SPEECH1);
            else if (this.phaseTimer < INTRO_END) this.setState(STATE_SPEECH2);
            else if (this.phaseTimer < PHASE1_MUSIC_AT) this.setState(STATE_TRANSITION);
            else this.setState(STATE_FLY_3);
        } else {
            this.setState(STATE_WALK_IDLE);
        }
    }
}
