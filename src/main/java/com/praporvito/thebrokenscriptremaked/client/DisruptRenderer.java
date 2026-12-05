package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.entity.DisruptEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class DisruptRenderer extends GeoEntityRenderer<DisruptEntity> {
    public DisruptRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new DisruptModel());
        this.shadowRadius = 0.4F;
    }
}
