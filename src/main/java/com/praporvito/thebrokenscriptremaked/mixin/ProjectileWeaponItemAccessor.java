package com.praporvito.thebrokenscriptremaked.mixin;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ProjectileWeaponItem.class)
public interface ProjectileWeaponItemAccessor {

    @Invoker("shoot")
    void tbsr$shoot(ServerLevel level, LivingEntity shooter, InteractionHand hand, ItemStack weapon,
                    List<ItemStack> projectileItems, float velocity, float inaccuracy, boolean isCrit,
                    @Nullable LivingEntity target);

    @Invoker("draw")
    static List<ItemStack> tbsr$draw(ItemStack weapon, ItemStack ammo, LivingEntity shooter) {
        throw new AssertionError();
    }
}
