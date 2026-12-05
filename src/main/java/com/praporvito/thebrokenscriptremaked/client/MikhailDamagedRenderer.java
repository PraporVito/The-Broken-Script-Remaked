package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.entity.MikhailDamagedEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class MikhailDamagedRenderer extends GeoEntityRenderer<MikhailDamagedEntity> {
    public MikhailDamagedRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new MikhailDamagedModel());
        this.shadowRadius = 0.6F;
    }

    @Override
    public RenderType getRenderType(MikhailDamagedEntity animatable, ResourceLocation texture,
                                    MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityTranslucent(texture);
    }
}
