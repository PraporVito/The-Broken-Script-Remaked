package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.entity.CircuitEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class CircuitRenderer extends GeoEntityRenderer<CircuitEntity> {
    public CircuitRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new CircuitModel());
        this.shadowRadius = 0.0F;
    }

    @Override
    public RenderType getRenderType(CircuitEntity animatable, ResourceLocation texture,
                                    @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityCutoutNoCull(texture);
    }
}
