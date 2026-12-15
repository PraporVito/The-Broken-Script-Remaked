package com.praporvito.thebrokenscriptremaked.mixin;

import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Alpha-лук: стрельба мгновенная, без натяжения (механика до Beta 1.8).
 * Каждое нажатие ПКМ сразу выпускает стрелу с полной силой, позволяя быстро стрелять.
 */
@Mixin(BowItem.class)
public class BowItemMixin {

    @Inject(method = "use", at = @At("HEAD"), cancellable = true)
    private void tbsr$instantShot(Level level, Player player, InteractionHand hand,
                                  CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
        ItemStack stack = player.getItemInHand(hand);
        ItemStack ammo = player.getProjectile(stack);
        boolean hasAmmo = !ammo.isEmpty();

        InteractionResultHolder<ItemStack> ret = net.neoforged.neoforge.event.EventHooks.onArrowNock(stack, level, player, hand, hasAmmo);
        if (ret != null) {
            cir.setReturnValue(ret);
            return;
        }

        if (!player.hasInfiniteMaterials() && !hasAmmo) {
            cir.setReturnValue(InteractionResultHolder.fail(stack));
            return;
        }

        if (level instanceof ServerLevel serverLevel) {
            int charge = net.neoforged.neoforge.event.EventHooks.onArrowLoose(stack, level, player, BowItem.MAX_DRAW_DURATION, true);
            if (charge < 0) {
                cir.setReturnValue(InteractionResultHolder.consume(stack));
                return;
            }

            List<ItemStack> projectiles = ProjectileWeaponItemAccessor.tbsr$draw(stack, ammo, player);
            if (!projectiles.isEmpty() && stack.getItem() instanceof ProjectileWeaponItem weapon) {
                ((ProjectileWeaponItemAccessor) (Object) weapon).tbsr$shoot(
                        serverLevel, player, hand, stack, projectiles, 3.0F, 1.0F, true, null);
            }

            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0F,
                    1.0F / (level.getRandom().nextFloat() * 0.4F + 1.2F) + 0.5F);
            player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
        }

        cir.setReturnValue(InteractionResultHolder.consume(stack));
    }
}
