package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.entity.DownloadEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class DownloadModel extends GeoModel<DownloadEntity> {
    @Override
    public ResourceLocation getModelResource(DownloadEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "geo/download.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(DownloadEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "textures/entity/download.png");
    }

    @Override
    public ResourceLocation getAnimationResource(DownloadEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "animations/download.animation.json");
    }
}
