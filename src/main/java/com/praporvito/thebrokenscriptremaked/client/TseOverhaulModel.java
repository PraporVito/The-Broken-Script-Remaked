package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.entity.TseOverhaulEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class TseOverhaulModel extends GeoModel<TseOverhaulEntity> {
    @Override
    public ResourceLocation getModelResource(TseOverhaulEntity a) {
        return ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "geo/tse_overhaul.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(TseOverhaulEntity a) {
        return ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "textures/entity/tse_overhaul.png");
    }

    @Override
    public ResourceLocation getAnimationResource(TseOverhaulEntity a) {
        return ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "animations/tse_overhaul.animation.json");
    }
}