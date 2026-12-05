package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.client.window.OldPauseScreen;
import com.praporvito.thebrokenscriptremaked.entity.IntegrityWeakEntity;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

@EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID, value = Dist.CLIENT)
public class IntegrityWeakClientHandler {

    private static final double SEARCH_RADIUS = 256.0;

    private static IntegrityWeakEntity activeBoss;
    private static IntegrityWeakEntity captureBoss;

    private static final int OVERLAY_BLACK_TICKS = 10;
    private static int lastOverlayStage = -1;
    private static long overlayStageChangeTick = -1L;

    public static boolean isCaptureActive() {
        return isValid(captureBoss) && captureBoss.getState() == IntegrityWeakEntity.STATE_CAPTURE;
    }

    public static boolean isEventActive() {
        return isValid(activeBoss);
    }

    private static boolean isValid(IntegrityWeakEntity boss) {
        Minecraft mc = Minecraft.getInstance();
        return boss != null && !boss.isRemoved() && boss.level() == mc.level;
    }

    private static IntegrityWeakEntity findBoss(boolean captureOnly) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return null;
        }

        IntegrityWeakEntity best = null;
        double bestDistance = Double.MAX_VALUE;

        for (Entity entity : mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(SEARCH_RADIUS))) {
            if (!(entity instanceof IntegrityWeakEntity boss) || !boss.getIsBoss()) {
                continue;
            }

            int state = boss.getState();
            if (captureOnly) {
                if (state != IntegrityWeakEntity.STATE_CAPTURE) {
                    continue;
                }
            } else if (state != IntegrityWeakEntity.STATE_CAPTURE
                    && state != IntegrityWeakEntity.STATE_DARK
                    && state != IntegrityWeakEntity.STATE_BOSS_CHASE
                    && state != IntegrityWeakEntity.STATE_BOSS_RESPAWN) {
                continue;
            }

            double distance = mc.player.distanceToSqr(boss);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = boss;
            }
        }

        return best;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }

        activeBoss = findBoss(false);
        captureBoss = activeBoss != null && activeBoss.getState() == IntegrityWeakEntity.STATE_CAPTURE
                ? activeBoss
                : null;

        if (activeBoss == null || activeBoss.getState() != IntegrityWeakEntity.STATE_BOSS_CHASE) {
            lastOverlayStage = -1;
            overlayStageChangeTick = -1L;
        }

        if (captureBoss == null) {
            return;
        }

        if (mc.screen != null && !(mc.screen instanceof PauseScreen) && !(mc.screen instanceof OldPauseScreen)) {
            mc.setScreen(null);
        }

        if (mc.options.getCameraType() != CameraType.FIRST_PERSON) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        }

        forcePlayerLook(mc.player, captureBoss);
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (!isCaptureActive()) {
            return;
        }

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
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (!isCaptureActive()) {
            return;
        }

        event.setCanceled(true);
        event.setSwingHand(false);
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }

        IntegrityWeakEntity boss = captureBoss;
        if (!isValid(boss) || boss.getState() != IntegrityWeakEntity.STATE_CAPTURE) {
            return;
        }

        float partialTick = (float) event.getPartialTick();
        Vec3 eye = mc.player.getEyePosition(partialTick);
        double targetX = Mth.lerp(partialTick, boss.xOld, boss.getX());
        double targetY = Mth.lerp(partialTick, boss.yOld, boss.getY()) + boss.getBbHeight() * 0.5;
        double targetZ = Mth.lerp(partialTick, boss.zOld, boss.getZ());

        double dx = targetX - eye.x;
        double dy = targetY - eye.y;
        double dz = targetZ - eye.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);

        float yaw = (float) (Mth.atan2(dz, dx) * 180.0 / Math.PI) - 90.0F;
        float pitch = (float) (-(Mth.atan2(dy, horizontal) * 180.0 / Math.PI));

        event.setYaw(yaw);
        event.setPitch(pitch);
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }

        IntegrityWeakEntity boss = activeBoss;
        if (!isValid(boss)) {
            return;
        }

        int state = boss.getState();
        int width = event.getGuiGraphics().guiWidth();
        int height = event.getGuiGraphics().guiHeight();

        if (state == IntegrityWeakEntity.STATE_DARK) {
            event.getGuiGraphics().fill(0, 0, width, height, 0xFF000000);
            return;
        }

        if (state != IntegrityWeakEntity.STATE_BOSS_CHASE) {
            return;
        }

        double distance = Math.sqrt(mc.player.distanceToSqr(boss));
        long gameTime = mc.level.getGameTime();

        // Разные оверлеи: corrupt1 -> corrupt2 -> corrupt3 -> screen.
        int stage;
        if (distance <= 15.0) {
            stage = 3;
        } else if (distance <= 20.0) {
            stage = 2;
        } else if (distance <= 35.0) {
            stage = 1;
        } else {
            stage = 0;
        }

        // Чёрный экран на 10 тиков именно при смене оверлея (например, corrupt3 -> screen),
        // а не между кадрами integrityscreen.
        if (stage != lastOverlayStage) {
            if (lastOverlayStage != -1) {
                overlayStageChangeTick = gameTime;
            }
            lastOverlayStage = stage;
        }

        if (overlayStageChangeTick >= 0 && gameTime - overlayStageChangeTick < OVERLAY_BLACK_TICKS) {
            event.getGuiGraphics().fill(0, 0, width, height, 0xFF000000);
            return;
        }

        ResourceLocation texture;
        if (stage == 3) {
            long pulse = gameTime % 30L;
            if (pulse < 10L) {
                texture = guiTexture("integrityscreen3");
            } else if (pulse < 20L) {
                texture = guiTexture("integrityscreen2");
            } else {
                texture = guiTexture("integrityscreen1");
            }
        } else if (stage == 2) {
            texture = guiTexture("integritycorrupt3");
        } else if (stage == 1) {
            texture = guiTexture("integritycorrupt2");
        } else {
            texture = guiTexture("integritycorrupt1");
        }

        event.getGuiGraphics().blit(texture, 0, 0, 0.0F, 0.0F, width, height, width, height);
    }

    private static void forcePlayerLook(LocalPlayer player, IntegrityWeakEntity boss) {
        Vec3 eye = player.getEyePosition(1.0F);
        double targetY = boss.getY() + boss.getBbHeight() * 0.5;

        double dx = boss.getX() - eye.x;
        double dy = targetY - eye.y;
        double dz = boss.getZ() - eye.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);

        float yaw = (float) (Mth.atan2(dz, dx) * 180.0 / Math.PI) - 90.0F;
        float pitch = (float) (-(Mth.atan2(dy, horizontal) * 180.0 / Math.PI));

        player.setYRot(yaw);
        player.setXRot(pitch);
        player.yRotO = yaw;
        player.xRotO = pitch;
        player.setYHeadRot(yaw);
    }

    private static ResourceLocation guiTexture(String name) {
        return ResourceLocation.fromNamespaceAndPath(
                TheBrokenScriptRemaked.MODID, "textures/gui/" + name + ".png"
        );
    }
}
