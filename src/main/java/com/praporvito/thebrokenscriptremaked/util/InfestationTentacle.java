package com.praporvito.thebrokenscriptremaked.util;

import com.praporvito.thebrokenscriptremaked.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class InfestationTentacle {
    private final Level level;
    private final List<Vec3> joints = new ArrayList<>();
    private final double segmentLength = 1.0;
    private Vec3 growthDirection;
    private final Random random = new Random();

    // КОРОЧЕ: максимум 20 блоков
    private final int maxSegments = 20;
    private final boolean growDownward;

    // МЕДЛЕННЕЕ: рост раз в 8 тиков (2.5 блока в секунду)
    private int growCooldown = 0;
    private final int growDelay = 8;

    public InfestationTentacle(Level level, Vec3 startPos, Vec3 initialDirection, boolean growDownward) {
        this.level = level;
        this.growthDirection = initialDirection.normalize();
        this.joints.add(startPos);
        this.growDownward = growDownward;
    }

    public InfestationTentacle(Level level, Vec3 startPos, Vec3 initialDirection) {
        this(level, startPos, initialDirection, false);
    }

    public void growAndTick(List<InfestationTentacle> globalTentacleList) {
        if (joints.size() >= maxSegments) return;

        growCooldown++;
        if (growCooldown < growDelay) return;
        growCooldown = 0;

        Vec3 tip = joints.get(0);
        changeDirectionOrFindTarget();

        Vec3 nextPos = tip.add(this.growthDirection.scale(segmentLength));
        BlockPos nextBlockPos = BlockPos.containing(nextPos.x, nextPos.y, nextPos.z);
        BlockState state = level.getBlockState(nextBlockPos);

        if (state.is(Blocks.BEDROCK) || state.is(Blocks.BARRIER)) return;

        if (!state.is(ModBlocks.CORRUPTION.get())) {
            level.setBlockAndUpdate(nextBlockPos, ModBlocks.CORRUPTION.get().defaultBlockState());
        }

        joints.add(0, nextPos);

        // Ветвление: 3% и только на 5-15 суставе
        if (joints.size() > 5 && joints.size() < 15 && random.nextFloat() < 0.03f && globalTentacleList.size() < 40) {
            Vec3 sideDir = new Vec3(growthDirection.z, 0, -growthDirection.x)
                    .add(random.nextDouble() - 0.5, random.nextDouble() - 0.5, random.nextDouble() - 0.5)
                    .normalize();

            // Ветки идут в ТУ ЖЕ сторону, что и родитель
            InfestationTentacle branch = new InfestationTentacle(level, tip, sideDir, growDownward);
            globalTentacleList.add(branch);
        }
    }

    private void changeDirectionOrFindTarget() {
        int size = this.joints.size();

        // МАЛЕНЬКАЯ волна (0.2 вместо 0.6)
        double waveX = Math.sin(size * 0.3) * 0.2;
        double waveZ = Math.cos(size * 0.25) * 0.2;
        double noiseX = (random.nextDouble() - 0.5) * 0.08;
        double noiseZ = (random.nextDouble() - 0.5) * 0.08;

        // СИЛЬНАЯ тяга в нужную сторону (в 5 раз больше горизонтали)
        double pullY = growDownward ? -0.8 : 0.8;

        this.growthDirection = new Vec3(
                this.growthDirection.x + waveX + noiseX,
                this.growthDirection.y + pullY,
                this.growthDirection.z + waveZ + noiseZ
        ).normalize();
    }

    public List<Vec3> getJoints() {
        return joints;
    }
}