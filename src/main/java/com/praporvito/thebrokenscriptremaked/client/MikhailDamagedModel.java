package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.entity.MikhailDamagedEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class MikhailDamagedModel extends GeoModel<MikhailDamagedEntity> {
    @Override
    public ResourceLocation getModelResource(MikhailDamagedEntity a) {
        return ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "geo/mikhail.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(MikhailDamagedEntity a) {
        return ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "textures/entity/mikhail.png");
    }

    @Override
    public ResourceLocation getAnimationResource(MikhailDamagedEntity a) {
        return ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "animations/mikhail.animation.json");
    }
}
