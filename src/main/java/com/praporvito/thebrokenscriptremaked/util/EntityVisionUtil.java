package com.praporvito.thebrokenscriptremaked.util;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

public final class EntityVisionUtil {
    private EntityVisionUtil() {}

    public static boolean isPlayerLookingAt(Player player, Entity entity, double range) {
        Vec3 eye = player.getEyePosition(1.0F);
        Vec3 look = player.getViewVector(1.0F);
        AABB box = entity.getBoundingBox();

        double dx = entity.getX() - eye.x;
        double dz = entity.getZ() - eye.z;
        if (dx * dx + dz * dz > range * range) {
            return false;
        }

        Vec3 end = eye.add(look.scale(range));
        Optional<Vec3> entityHit = box.inflate(0.5D).clip(eye, end);
        if (entityHit.isEmpty()) {
            return false;
        }

        HitResult blockHit = player.level().clip(new ClipContext(
                eye,
                entityHit.get(),
                ClipContext.Block.VISUAL,
                ClipContext.Fluid.NONE,
                player
        ));

        return blockHit.getType() == HitResult.Type.MISS;
    }

    public static void faceTarget(Mob mob, Entity target) {
        double dx = target.getX() - mob.getX();
        double dz = target.getZ() - mob.getZ();
        float yaw = (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;

        mob.setYRot(yaw);
        mob.setYHeadRot(yaw);
        mob.yBodyRot = yaw;
        mob.yHeadRot = yaw;
    }
}
