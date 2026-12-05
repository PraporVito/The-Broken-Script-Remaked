package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.entity.MikhailCorruptedEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class MikhailCorruptedRenderer extends GeoEntityRenderer<MikhailCorruptedEntity> {
    public MikhailCorruptedRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new MikhailCorruptedModel());
        this.shadowRadius = 1.2F;
    }

    @Override
    public RenderType getRenderType(MikhailCorruptedEntity animatable, ResourceLocation texture,
                                    MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }
}
