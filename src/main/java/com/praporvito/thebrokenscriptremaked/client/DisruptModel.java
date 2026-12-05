package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.entity.DisruptEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class DisruptModel extends GeoModel<DisruptEntity> {
    @Override
    public ResourceLocation getModelResource(DisruptEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "geo/disrupt.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(DisruptEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "textures/entity/disrupt.png");
    }

    @Override
    public ResourceLocation getAnimationResource(DisruptEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "animations/disrupt.animation.json");
    }
}
