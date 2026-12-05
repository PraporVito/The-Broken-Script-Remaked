package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.entity.BobickEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class BobickModel extends GeoModel<BobickEntity> {
    @Override
    public ResourceLocation getModelResource(BobickEntity a) {
        return ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "geo/bobick.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(BobickEntity a) {
        if (a != null && a.getTextureState() == 1) {
            return ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "textures/entity/bobick_angry.png");
        }
        return ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "textures/entity/bobick_stalk.png");
    }

    @Override
    public ResourceLocation getAnimationResource(BobickEntity a) {
        return ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "animations/bobick.animation.json");
    }
}