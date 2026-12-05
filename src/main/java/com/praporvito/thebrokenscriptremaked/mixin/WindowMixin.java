package com.praporvito.thebrokenscriptremaked.mixin;

import com.mojang.blaze3d.platform.Window;
import com.praporvito.thebrokenscriptremaked.client.EventMenuHandler;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Window.class)
public class WindowMixin {

    @Inject(method = "setTitle", at = @At("HEAD"), cancellable = true)
    private void forceCustomTitle(String title, CallbackInfo ci) {
        Window window = (Window) (Object) this;

        // Принудительно ставим твой заголовок
        GLFW.glfwSetWindowTitle(window.getWindow(), "Minecraft Alpha v1.0.15");

        // Отменяем оригинальный метод, чтобы игра не перезаписала его обратно
        ci.cancel();
    }

    /**
     * Blocks both the window close button (X) and Alt+F4 while a scripted event
     * is running. The close request is cleared, otherwise the game would quit
     * immediately after the event ends.
     */
    @Inject(method = "shouldClose", at = @At("HEAD"), cancellable = true)
    private void blockWindowCloseDuringEvent(CallbackInfoReturnable<Boolean> cir) {
        if (!EventMenuHandler.isMenuLocked()) {
            return;
        }

        Window window = (Window) (Object) this;
        GLFW.glfwSetWindowShouldClose(window.getWindow(), false);
        cir.setReturnValue(false);
    }
}
