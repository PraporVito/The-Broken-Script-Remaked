package com.praporvito.thebrokenscriptremaked.mixin;

import com.praporvito.thebrokenscriptremaked.client.EntityScareHandler;
import net.minecraft.client.GameNarrator;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameNarrator.class)
public class NarratorChatListenerMixin {

    @Inject(method = "say", at = @At("HEAD"), cancellable = true)
    private void muteVanillaNarrator(Component message, CallbackInfo ci) {
        if (!EntityScareHandler.allowNarrator) {
            ci.cancel();
        }
    }
}