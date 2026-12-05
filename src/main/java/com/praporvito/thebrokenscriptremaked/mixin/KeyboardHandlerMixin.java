package com.praporvito.thebrokenscriptremaked.mixin;

import com.praporvito.thebrokenscriptremaked.client.EventMenuHandler;
import com.praporvito.thebrokenscriptremaked.client.IntegrityWeakClientHandler;
import com.praporvito.thebrokenscriptremaked.client.window.OldPauseScreen;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(KeyboardHandler.class)
public class KeyboardHandlerMixin {

   // Полностью отключаем все комбинации F3 + (B, G, H, Q, A, T, C, N, F4 и т.д.)
   @Inject(method = "handleDebugKeys", at = @At("HEAD"), cancellable = true)
   private void disableAllDebugCombos(int key, CallbackInfoReturnable<Boolean> cir) {
      cir.setReturnValue(false);
   }

   @Inject(
           method = "keyPress",
           at = @At("HEAD"),
           cancellable = true
   )
   private void onKeyPress(long window, int key, int scancode, int action, int modifiers, CallbackInfo ci) {
      Minecraft mc = Minecraft.getInstance();

      // During a scripted event ESC opens the pause menu, but the game itself keeps running.
      if (key == GLFW.GLFW_KEY_ESCAPE && action == GLFW.GLFW_PRESS && EventMenuHandler.isMenuLocked()) {
         if (mc.screen == null) {
            mc.setScreen(new PauseScreen(true));
            ci.cancel();
            return;
         }

         if (mc.screen instanceof PauseScreen || mc.screen instanceof OldPauseScreen) {
            mc.setScreen(null);
            ci.cancel();
            return;
         }
      }

      if (IntegrityWeakClientHandler.isCaptureActive() && key != GLFW.GLFW_KEY_ESCAPE) {
         ci.cancel();
         return;
      }

      if (key == GLFW.GLFW_KEY_F3 && mc.screen == null) {
         ci.cancel();
         return;
      }

      if (key == GLFW.GLFW_KEY_F5 && action == GLFW.GLFW_PRESS && mc.screen == null) {
         CameraType current = mc.options.getCameraType();
         if (current == CameraType.FIRST_PERSON) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
         } else {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
         }

         ci.cancel();
      }
   }
}
