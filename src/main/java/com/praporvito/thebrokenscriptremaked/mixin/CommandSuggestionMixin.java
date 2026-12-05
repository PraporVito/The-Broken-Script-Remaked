 package com.praporvito.thebrokenscriptremaked.mixin;

import com.praporvito.thebrokenscriptremaked.AlphaContentFilter;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.stream.StreamSupport;

 @Mixin(SharedSuggestionProvider.class)
 public interface CommandSuggestionMixin {

     @ModifyVariable(
             method = "suggestResource(Ljava/lang/Iterable;Lcom/mojang/brigadier/suggestion/SuggestionsBuilder;)Ljava/util/concurrent/CompletableFuture;",
             at = @At("HEAD"),
             argsOnly = true
     )
     private static Iterable<ResourceLocation> filterCommandSuggestions(Iterable<ResourceLocation> resources) {
         return StreamSupport.stream(resources.spliterator(), false)
                 .filter(id -> {
                       //Фильтруем только если этот ID относится к зарегистрированным блокам или предметам
                     boolean isBlockOrItem = BuiltInRegistries.BLOCK.containsKey(id) || BuiltInRegistries.ITEM.containsKey(id);
                     if (isBlockOrItem) {
                         return AlphaContentFilter.isAllowedInAlpha(id);
                     }
                     return true;
                 })
                 .toList();
     }
 }
