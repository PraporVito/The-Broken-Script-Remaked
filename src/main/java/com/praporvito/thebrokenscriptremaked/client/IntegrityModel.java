package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.entity.AbstractIntegrityEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class IntegrityModel<T extends AbstractIntegrityEntity> extends GeoModel<T> {
    private static final ResourceLocation MODEL =
            ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "geo/integritywip.geo.json");
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "textures/entity/integrity.png");
    private static final ResourceLocation ANIMATION =
            ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "animations/integrity.animation.json");

    @Override
    public ResourceLocation getModelResource(T animatable) { return MODEL; }

    @Override
    public ResourceLocation getTextureResource(T animatable) { return TEXTURE; }

    @Override
    public ResourceLocation getAnimationResource(T animatable) { return ANIMATION; }
}
