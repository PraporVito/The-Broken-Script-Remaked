package com.praporvito.thebrokenscriptremaked.util;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class EntityVisionUtil {
    private EntityVisionUtil() {}

    public static boolean isPlayerLookingAt(Player player, Entity entity, double range) {
        // 1. Считаем только ГОРИЗОНТАЛЬНОЕ расстояние (чтобы высота моба не ломала проверку)
        Vec3 eye = player.getEyePosition(1.0F);
        Vec3 look = player.getViewVector(1.0F).normalize(); // getViewVector надежнее на сервере
        AABB box = entity.getBoundingBox();

        double dx = entity.getX() - eye.x;
        double dz = entity.getZ() - eye.z;
        if (dx * dx + dz * dz > range * range) {
            return false; // Слишком далеко по горизонтали
        }

        // 2. Проверяем, пересекает ли луч взгляда хитбокс моба (с запасом 0.5 блока)
        Vec3 end = eye.add(look.scale(range));
        return box.inflate(0.5D).clip(eye, end).isPresent();
    }
}