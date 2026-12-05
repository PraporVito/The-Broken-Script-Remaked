package com.praporvito.thebrokenscriptremaked.mixin;

import com.mojang.serialization.Lifecycle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldOpenFlows.class)
public class WorldOpenFlowsMixin {

    // 1. Пропуск при создании нового мира
    @Inject(method = "confirmWorldCreation", at = @At("HEAD"), cancellable = true)
    private static void skipExperimentalCreation(Minecraft minecraft, CreateWorldScreen screen, Lifecycle lifecycle, Runnable loadWorld, boolean skipWarnings, CallbackInfo ci) {
        if (lifecycle != Lifecycle.stable()) {
            loadWorld.run();
            ci.cancel();
        }
    }

    // 2. Пропуск при загрузке существующего мира
    @Inject(method = "askForBackup", at = @At("HEAD"), cancellable = true)
    private void skipExperimentalBackupWarning(net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess levelStorage, boolean customize, Runnable loadLevel, Runnable onCancel, CallbackInfo ci) {
        loadLevel.run();
        ci.cancel();
    }
}
