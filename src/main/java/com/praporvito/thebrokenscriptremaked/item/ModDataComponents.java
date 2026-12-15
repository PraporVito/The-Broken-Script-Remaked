package com.praporvito.thebrokenscriptremaked.item;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, TheBrokenScriptRemaked.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<LoreBookContent>> LORE_BOOK_CONTENT =
            DATA_COMPONENTS.registerComponentType("lore_book_content", builder -> builder
                    .persistent(LoreBookContent.CODEC)
                    .networkSynchronized(LoreBookContent.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<LorePageContent>> LORE_PAGE_CONTENT =
            DATA_COMPONENTS.registerComponentType("lore_page_content", builder -> builder
                    .persistent(LorePageContent.CODEC)
                    .networkSynchronized(LorePageContent.STREAM_CODEC));

    private ModDataComponents() {
    }
}
