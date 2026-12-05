package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.entity.IntegrityWeakEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class IntegrityWeakModel extends GeoModel<IntegrityWeakEntity> {
    @Override
    public ResourceLocation getModelResource(IntegrityWeakEntity a) {
        return ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "geo/integrityweak.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(IntegrityWeakEntity a) {
        return ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "textures/entity/integrityweak.png");
    }

    @Override
    public ResourceLocation getAnimationResource(IntegrityWeakEntity a) {
        return ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "animations/integrityweak.animation.json");
    }
}