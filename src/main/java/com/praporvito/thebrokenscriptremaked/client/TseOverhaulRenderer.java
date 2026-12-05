package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.entity.TseOverhaulEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class TseOverhaulRenderer extends GeoEntityRenderer<TseOverhaulEntity> {
    public TseOverhaulRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new TseOverhaulModel());
        this.shadowRadius = 2.0F;
    }

    @Override
    public RenderType getRenderType(TseOverhaulEntity animatable, ResourceLocation texture,
                                    MultiBufferSource bufferSource, float partialTick) {
        // Без этого GeckoLib использует entityCutoutNoCull, где альфа бинарная:
        // все полупрозрачные пиксели (0 < a < 255) вырезаются.
        return RenderType.entityTranslucent(texture);
    }
}