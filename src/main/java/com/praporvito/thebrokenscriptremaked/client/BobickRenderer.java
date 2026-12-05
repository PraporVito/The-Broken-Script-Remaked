package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.entity.BobickEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class BobickRenderer extends GeoEntityRenderer<BobickEntity> {

    public BobickRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new BobickModel());
        this.shadowRadius = 1.0F;
    }

    @Override
    public RenderType getRenderType(BobickEntity animatable, ResourceLocation texture, MultiBufferSource bufferSource, float partialTick) {
        // Включаем альфа-смешивание для плавной прозрачности
        return RenderType.entityTranslucent(texture);
    }
}