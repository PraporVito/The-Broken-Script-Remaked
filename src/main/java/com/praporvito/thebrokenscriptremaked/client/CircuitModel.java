package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.entity.CircuitEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

public class CircuitModel extends GeoModel<CircuitEntity> {
    @Override
    public ResourceLocation getModelResource(CircuitEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "geo/circuit.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(CircuitEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "textures/entity/circuit.png");
    }

    @Override
    public ResourceLocation getAnimationResource(CircuitEntity animatable) {
        return ResourceLocation.fromNamespaceAndPath(TheBrokenScriptRemaked.MODID, "animations/circuit.animation.json");
    }
}
