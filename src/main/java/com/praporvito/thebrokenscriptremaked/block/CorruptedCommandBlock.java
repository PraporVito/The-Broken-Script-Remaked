package com.praporvito.thebrokenscriptremaked.block;

import com.praporvito.thebrokenscriptremaked.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class CorruptedCommandBlock extends Block {
    public CorruptedCommandBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide) {
            // Жёсткий звук скримера (pitch = 0.5f для искажения)
            level.playSound(null, pos, ModSounds.THE_END_IS_NEAR.get(), SoundSource.HOSTILE, 2.0F, 0.5F);

            // Наносим урон (например, 6 единиц = 3 сердца)
            player.hurt(level.damageSources().magic(), 6.0F);

            // Чёрный экран на 1 секунду (20 тиков) через Слепоту + Тьму
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 1, false, false, false));
            player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 1, false, false, false));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
