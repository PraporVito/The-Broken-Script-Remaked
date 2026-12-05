package com.praporvito.thebrokenscriptremaked.util;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Blocks;

import java.util.Optional;

public class RegistryLookupHelper {

    public static RegistryOps.RegistryInfoLookup wrap(RegistryOps.RegistryInfoLookup originalLookup) {
        return new RegistryOps.RegistryInfoLookup() {
            @Override
            public <T> Optional<RegistryOps.RegistryInfo<T>> lookup(ResourceKey<? extends Registry<? extends T>> key) {
                Optional<RegistryOps.RegistryInfo<T>> original = originalLookup.lookup(key);

                if (key.equals(Registries.BLOCK)) {
                    return original.map(info -> new RegistryOps.RegistryInfo<>(
                            info.owner(), // В 1.20.1+ RegistryInfo обычно принимает (HolderOwner<T>, HolderGetter<T>, Lifecycle)
                            wrapBlockGetter(info.getter()),
                            info.elementsLifecycle()
                    ));
                }
                return original;
            }
        };
    }

    private static <T> HolderGetter<T> wrapBlockGetter(HolderGetter<T> delegate) {
        return new HolderGetter<T>() {
            @SuppressWarnings("unchecked")
            private Holder.Reference<T> fallback() {
                return (Holder.Reference<T>) Blocks.STONE.builtInRegistryHolder();
            }

            @Override
            public Optional<Holder.Reference<T>> get(ResourceKey<T> key) {
                return delegate.get(key).or(() -> Optional.of(fallback()));
            }

            @Override
            public Holder.Reference<T> getOrThrow(ResourceKey<T> key) {
                return delegate.get(key).orElseGet(this::fallback);
            }

            @Override
            public Optional<HolderSet.Named<T>> get(TagKey<T> key) {
                return delegate.get(key);
            }

            @Override
            public HolderSet.Named<T> getOrThrow(TagKey<T> key) {
                return delegate.getOrThrow(key);
            }
        };
    }
}
