package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.entity.IntegrityWeakEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class IntegrityWeakModel extends GeoModel<IntegrityWeakEntity> {
    private static final ResourceLocation MODEL =
            ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "geo/integrityweak.geo.json");
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "textures/entity/integrityweak.png");
    private static final ResourceLocation ANIMATION =
            ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "animations/integrityweak.animation.json");

    @Override
    public ResourceLocation getModelResource(IntegrityWeakEntity animatable) { return MODEL; }

    @Override
    public ResourceLocation getTextureResource(IntegrityWeakEntity animatable) { return TEXTURE; }

    @Override
    public ResourceLocation getAnimationResource(IntegrityWeakEntity animatable) { return ANIMATION; }
}
