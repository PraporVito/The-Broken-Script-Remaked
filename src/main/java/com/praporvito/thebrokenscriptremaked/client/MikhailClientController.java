package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.entity.MikhailCorruptedEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * Клиентская часть атаки corrupted Михаила. Пока сущность в состоянии
 * intro/angry/chase — блокируем ввод и принудительно смотрим на неё.
 */
@EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID, value = Dist.CLIENT)
public final class MikhailClientController {
    private static int entityId = -1;

    private MikhailClientController() {}

    public static void start(int id) {
        entityId = id;
    }

    private static MikhailCorruptedEntity activeEntity() {
        Minecraft mc = Minecraft.getInstance();
        if (entityId < 0 || mc.level == null || mc.player == null) return null;
        Entity entity = mc.level.getEntity(entityId);
        if (entity instanceof MikhailCorruptedEntity corrupted
                && corrupted.getState() != MikhailCorruptedEntity.STATE_IDLE) {
            return corrupted;
        }
        return null;
    }

    public static boolean isActive() {
        return activeEntity() != null;
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (!isActive()) return;
        if (event.getEntity() != Minecraft.getInstance().player) return;

        Input input = event.getInput();
        input.leftImpulse = 0.0F;
        input.forwardImpulse = 0.0F;
        input.up = false;
        input.down = false;
        input.left = false;
        input.right = false;
        input.jumping = false;
        input.shiftKeyDown = false;
    }

    @SubscribeEvent
    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        MikhailCorruptedEntity entity = activeEntity();
        if (entity == null) return;

        Minecraft mc = Minecraft.getInstance();
        Vec3 eye = mc.player.getEyePosition((float) event.getPartialTick());
        Vec3 target = entity.getBoundingBox().getCenter();
        double dx = target.x - eye.x;
        double dy = target.y - eye.y;
        double dz = target.z - eye.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);

        event.setYaw((float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F);
        event.setPitch((float) (-(Mth.atan2(dy, horizontal) * (180.0D / Math.PI))));
    }
}
