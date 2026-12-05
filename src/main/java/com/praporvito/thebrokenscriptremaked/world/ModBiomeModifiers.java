package com.praporvito.thebrokenscriptremaked.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.ModifiableBiomeInfo;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.Set;
import java.util.function.Supplier;

public class ModBiomeModifiers {
    public static final DeferredRegister<MapCodec<? extends BiomeModifier>> BIOME_MODIFIERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS, "thebrokenscriptremaked");

    public static final Set<String> FEATURES_TO_REMOVE = Set.of(
            // Камни и жеоды
            "ore_granite_upper", "ore_granite_lower",
            "ore_diorite_upper", "ore_diorite_lower",
            "ore_andesite_upper", "ore_andesite_lower",
            "ore_tuff",
            "amethyst_geode",
            "monster_room", "monster_room_deep",

            // Тыквы, арбузы, ягоды, кувшинки, лианы
            "patch_pumpkin",
            "patch_melon",
            "patch_berry_common",
            "patch_berry_rare",
            "glow_lichen",
            "vines",
            "patch_waterlily",
            "sea_pickle",
            "warm_ocean_vegetation",

            // Современные цветы
            "flower_flower_forest", "flower_swamp", "flower_meadow",
            "patch_sunflower", "patch_lilac", "patch_rose_bush", "patch_peony"
    );

    public static final MapCodec<RemoveFeaturesModifier> REMOVE_FEATURES_CODEC = MapCodec.unit(RemoveFeaturesModifier::new);

    public static final Supplier<MapCodec<? extends BiomeModifier>> REMOVE_FEATURES =
            BIOME_MODIFIERS.register("remove_features", () -> REMOVE_FEATURES_CODEC);

    public record RemoveFeaturesModifier() implements BiomeModifier {
        @Override
        public void modify(Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
            if (phase == Phase.REMOVE) {
                for (GenerationStep.Decoration step : GenerationStep.Decoration.values()) {
                    builder.getGenerationSettings().getFeatures(step).removeIf(ModBiomeModifiers::isForbidden);
                }
            }
        }

        @Override
        public MapCodec<? extends BiomeModifier> codec() {
            return REMOVE_FEATURES_CODEC;
        }
    }

    private static boolean isForbidden(Holder<PlacedFeature> holder) {
        return holder.unwrapKey().map(key -> {
            ResourceLocation loc = key.location();
            if (!loc.getNamespace().equals("minecraft")) return false;

            String path = loc.getPath();
            return FEATURES_TO_REMOVE.contains(path)
                    || path.contains("seagrass")
                    || path.contains("kelp")
                    || path.startsWith("patch_grass")
                    || path.startsWith("patch_tall_grass")
                    || path.startsWith("patch_fern")
                    || path.startsWith("patch_large_fern");
        }).orElse(false);
    }
}
