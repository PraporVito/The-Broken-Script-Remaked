package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.client.window.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.ConfirmExperimentalFeaturesScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

@EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID, value = Dist.CLIENT)
public class MenuReplacer {

    @SubscribeEvent
    public static void onScreenOpening(ScreenEvent.Opening event) {
        Screen newScreen = event.getNewScreen();
        if (newScreen instanceof TitleScreen) {
            event.setNewScreen(new OldTitleScreen());
        } else if (newScreen instanceof PauseScreen) {
            event.setNewScreen(new OldPauseScreen());
        } else if (newScreen instanceof OptionsScreen) {
            event.setNewScreen(new OldOptionsScreen(Minecraft.getInstance().screen));
        } else if (newScreen instanceof JoinMultiplayerScreen) {
            event.setNewScreen(new OldDirectConnectScreen());
        } else if (newScreen instanceof SelectWorldScreen) {
            event.setNewScreen(new OldSelectWorldScreen());
        } else if (newScreen instanceof CreateWorldScreen) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof ConfirmExperimentalFeaturesScreen) {
            for (GuiEventListener listener : event.getListenersList()) {
                if (listener instanceof Button button
                        && button.getMessage().equals(Component.translatable("selectWorld.backupJoinSkipButton"))) {
                    button.onPress();
                    break;
                }
            }
        }
    }
}
