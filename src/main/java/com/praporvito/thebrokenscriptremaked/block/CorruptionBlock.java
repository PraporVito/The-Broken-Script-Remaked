package com.praporvito.thebrokenscriptremaked.block;

import com.praporvito.thebrokenscriptremaked.entity.IntegrityBossEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class CorruptionBlock extends Block {
    public CorruptionBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // Порча замирает, если босса нет в радиусе 64 блоков
        boolean bossIsAlive = !level.getEntitiesOfClass(IntegrityBossEntity.class, new AABB(pos).inflate(64.0D),
                entity -> !entity.isDeadOrDying()).isEmpty();

        if (!bossIsAlive) return;

        // Шанс заражения 50% на каждый тик
        if (random.nextFloat() < 0.5f) {
            Direction dir = Direction.getRandom(random);
            BlockPos targetPos = pos.relative(dir);
            BlockState targetState = level.getBlockState(targetPos);

            // Не заражаем бедрок, барьеры и саму порчу
            if (targetState.is(Blocks.BEDROCK) || targetState.is(Blocks.BARRIER) || targetState.is(this)) {
                return;
            }

            // Заменяем абсолютно любой блок на порчу
            level.setBlockAndUpdate(targetPos, this.defaultBlockState());
        }
    }
}