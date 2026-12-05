package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.entity.AbstractIntegrityEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class IntegrityRenderer<T extends AbstractIntegrityEntity> extends GeoEntityRenderer<T> {
    public IntegrityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new IntegrityModel<>());
    }

    @Override
    protected float getShadowRadius(T animatable) {
        return animatable.isBoss() ? 2.0F : 1.0F;
    }
}