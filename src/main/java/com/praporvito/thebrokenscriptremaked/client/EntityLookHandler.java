package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.entity.ITbsLookable;
import com.praporvito.thebrokenscriptremaked.network.ClientLookAtPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID, value = Dist.CLIENT)
public class EntityLookHandler {

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null) return;

        // Отправляем пакет раз в 2 тика (чтобы не спамить сеть)
        if (mc.player.tickCount % 2 != 0) return;

        Frustum frustum = event.getFrustum();
        Vec3 eye = event.getCamera().getPosition();
        Vec3 look = new Vec3(event.getCamera().getLookVector()).normalize();
        Vec3 end = eye.add(look.scale(100.0D));

        for (Entity e : mc.level.getEntitiesOfClass(Entity.class, mc.player.getBoundingBox().inflate(100.0D), ent -> ent instanceof ITbsLookable)) {
            AABB box = e.getBoundingBox();

            // 1. Проверка FOV (находится ли в пирамиде видимости)
            if (frustum.isVisible(box)) {

                // 2. Проверка перекрытия блоками (прячем ли мы его за стеной)
                Vec3 center = box.getCenter();
                ClipContext ctx = new ClipContext(eye, center, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player);

                if (mc.level.clip(ctx).getType() == HitResult.Type.MISS) {
                    // 3. Проверка прямого взгляда (пересекает ли перекрестие хитбокс)
                    boolean isDirect = box.inflate(1.0D).clip(eye, end).isPresent();

                    // Отправляем пакет с обоими флагами
                    PacketDistributor.sendToServer(new ClientLookAtPayload(e.getId(), isDirect));
                }
            }
        }
    }
}