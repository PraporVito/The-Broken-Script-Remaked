package com.praporvito.thebrokenscriptremaked.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractChestBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Alpha-style chests: instead of the 3D chest model render a full cube
 * with the chest texture wrapped over its faces.
 */
@Mixin(ChestRenderer.class)
public abstract class ChestRendererMixin {

    @Shadow
    private boolean xmasTextures;

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void tbsr$renderAsCube(
            BlockEntity blockEntity,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay,
            CallbackInfo ci
    ) {
        Level level = blockEntity.getLevel();
        BlockState state = level != null
                ? blockEntity.getBlockState()
                : Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH);
        if (!(state.getBlock() instanceof AbstractChestBlock<?>)) {
            return;
        }

        ci.cancel();

        float rotation = state.getValue(ChestBlock.FACING).toYRot();
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-rotation));
        poseStack.translate(-0.5F, -0.5F, -0.5F);

        Material material = Sheets.chooseMaterial(blockEntity, ChestType.SINGLE, this.xmasTextures);
        VertexConsumer consumer = material.buffer(bufferSource, RenderType::entityCutout);
        tbsr$renderCube(consumer, poseStack.last(), packedLight, packedOverlay);

        poseStack.popPose();
    }

    @Unique
    private static void tbsr$renderCube(VertexConsumer consumer, PoseStack.Pose pose, int light, int overlay) {
        final float lo = 0.0F;
        final float hi = 1.0F;
        final float split = lo + (hi - lo) * (2.0F / 3.0F);
        final float size = 64.0F;

        // West (-X): lid strip then bottom strip
        tbsr$quad(consumer, pose, light, overlay, -1.0F, 0.0F, 0.0F,
                new float[]{lo, lo, lo, lo},
                new float[]{split, split, hi, hi},
                new float[]{lo, hi, hi, lo},
                new float[]{14.0F, 0.0F, 0.0F, 14.0F},
                new float[]{14.0F, 14.0F, 19.0F, 19.0F}, size);
        tbsr$quad(consumer, pose, light, overlay, -1.0F, 0.0F, 0.0F,
                new float[]{lo, lo, lo, lo},
                new float[]{lo, lo, split, split},
                new float[]{lo, hi, hi, lo},
                new float[]{14.0F, 0.0F, 0.0F, 14.0F},
                new float[]{33.0F, 33.0F, 43.0F, 43.0F}, size);

        // North (-Z)
        tbsr$quad(consumer, pose, light, overlay, 0.0F, 0.0F, -1.0F,
                new float[]{hi, lo, lo, hi},
                new float[]{split, split, hi, hi},
                new float[]{lo, lo, lo, lo},
                new float[]{28.0F, 14.0F, 14.0F, 28.0F},
                new float[]{14.0F, 14.0F, 19.0F, 19.0F}, size);
        tbsr$quad(consumer, pose, light, overlay, 0.0F, 0.0F, -1.0F,
                new float[]{hi, lo, lo, hi},
                new float[]{lo, lo, split, split},
                new float[]{lo, lo, lo, lo},
                new float[]{28.0F, 14.0F, 14.0F, 28.0F},
                new float[]{33.0F, 33.0F, 43.0F, 43.0F}, size);

        // East (+X)
        tbsr$quad(consumer, pose, light, overlay, 1.0F, 0.0F, 0.0F,
                new float[]{hi, hi, hi, hi},
                new float[]{split, split, hi, hi},
                new float[]{hi, lo, lo, hi},
                new float[]{42.0F, 28.0F, 28.0F, 42.0F},
                new float[]{14.0F, 14.0F, 19.0F, 19.0F}, size);
        tbsr$quad(consumer, pose, light, overlay, 1.0F, 0.0F, 0.0F,
                new float[]{hi, hi, hi, hi},
                new float[]{lo, lo, split, split},
                new float[]{hi, lo, lo, hi},
                new float[]{42.0F, 28.0F, 28.0F, 42.0F},
                new float[]{33.0F, 33.0F, 43.0F, 43.0F}, size);

        // South (+Z, front with lock)
        tbsr$quad(consumer, pose, light, overlay, 0.0F, 0.0F, 1.0F,
                new float[]{lo, hi, hi, lo},
                new float[]{split, split, hi, hi},
                new float[]{hi, hi, hi, hi},
                new float[]{56.0F, 42.0F, 42.0F, 56.0F},
                new float[]{14.0F, 14.0F, 19.0F, 19.0F}, size);
        tbsr$quad(consumer, pose, light, overlay, 0.0F, 0.0F, 1.0F,
                new float[]{lo, hi, hi, lo},
                new float[]{lo, lo, split, split},
                new float[]{hi, hi, hi, hi},
                new float[]{56.0F, 42.0F, 42.0F, 56.0F},
                new float[]{33.0F, 33.0F, 43.0F, 43.0F}, size);

        // Top (+Y): lid top
        tbsr$quad(consumer, pose, light, overlay, 0.0F, 1.0F, 0.0F,
                new float[]{hi, lo, lo, hi},
                new float[]{hi, hi, hi, hi},
                new float[]{lo, lo, hi, hi},
                new float[]{42.0F, 28.0F, 28.0F, 42.0F},
                new float[]{14.0F, 14.0F, 0.0F, 0.0F}, size);

        // Bottom (-Y): chest bottom
        tbsr$quad(consumer, pose, light, overlay, 0.0F, -1.0F, 0.0F,
                new float[]{hi, lo, lo, hi},
                new float[]{lo, lo, lo, lo},
                new float[]{hi, hi, lo, lo},
                new float[]{28.0F, 14.0F, 14.0F, 28.0F},
                new float[]{19.0F, 19.0F, 33.0F, 33.0F}, size);
    }

    @Unique
    private static void tbsr$quad(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            int light,
            int overlay,
            float nx, float ny, float nz,
            float[] xs, float[] ys, float[] zs,
            float[] us, float[] vs,
            float textureSize
    ) {
        for (int i = 0; i < 4; i++) {
            consumer.addVertex(pose, xs[i], ys[i], zs[i])
                    .setColor(-1)
                    .setUv(us[i] / textureSize, vs[i] / textureSize)
                    .setOverlay(overlay)
                    .setLight(light)
                    .setNormal(pose, nx, ny, nz);
        }
    }
}
