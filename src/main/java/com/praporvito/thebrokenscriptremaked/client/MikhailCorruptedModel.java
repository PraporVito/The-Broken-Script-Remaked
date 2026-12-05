package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.entity.MikhailCorruptedEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class MikhailCorruptedModel extends GeoModel<MikhailCorruptedEntity> {
    @Override
    public ResourceLocation getModelResource(MikhailCorruptedEntity a) {
        return ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "geo/mikhail_corrupted.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(MikhailCorruptedEntity a) {
        return ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "textures/entity/mikhail_corrupted.png");
    }

    @Override
    public ResourceLocation getAnimationResource(MikhailCorruptedEntity a) {
        return ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "animations/mikhail_corrupted.animation.json");
    }
}
