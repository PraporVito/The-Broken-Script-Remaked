package com.praporvito.thebrokenscriptremaked.mixin;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.Optional;

@Mixin(Structure.class)
public class StructureMixin {
    @Inject(method = "findValidGenerationPoint", at = @At("HEAD"), cancellable = true)
    private void cancelModernStructures(Structure.GenerationContext context, CallbackInfoReturnable<Optional<Structure.GenerationStub>> cir) {
        String path = context.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .getKey((Structure) (Object) this).getPath();

        if (path.equals("ocean_monument") || path.equals("woodland_mansion") || path.equals("pillager_outpost") ||
                path.equals("ancient_city") || path.equals("ruined_portal") || path.equals("bastion_remnant") ||
                path.equals("end_city") || path.equals("ocean_ruin") || path.equals("shipwreck") ||
                path.equals("buried_treasure") || path.equals("trail_ruins") || path.equals("trial_chambers")) {
            cir.setReturnValue(Optional.empty());
        }
    }
}