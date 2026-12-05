package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.client.window.OldPauseScreen;
import com.praporvito.thebrokenscriptremaked.entity.TseOverhaulEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPauseChangeEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.util.Locale;

/**
 * Replaces the old "ESC is cancelled" behaviour during scripted events.
 * The pause menu is still allowed to open, but the game never actually pauses
 * and the exit button is disabled.
 */
@EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID, value = Dist.CLIENT)
public final class EventMenuHandler {

    private EventMenuHandler() {
    }

    public static boolean isMenuLocked() {
        return IntegrityWeakClientHandler.isEventActive()
                || TheBrokenScriptRemaked.ClientEvents.isBobickChasing()
                || TheBrokenScriptRemaked.ClientEvents.isIntegrityBossNear()
                || TheBrokenScriptRemaked.ClientEvents.isIntegrityMonsterNear()
                || isTseNear();
    }

    /**
     * The Server's End event is active while the TSE entity is around the player.
     */
    private static boolean isTseNear() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return false;
        }

        for (Entity entity : mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(128.0))) {
            if (entity instanceof TseOverhaulEntity) {
                return true;
            }
        }

        return false;
    }

    private static boolean isPauseScreen(Screen screen) {
        return screen instanceof PauseScreen || screen instanceof OldPauseScreen;
    }

    @SubscribeEvent
    public static void onPauseChange(ClientPauseChangeEvent.Pre event) {
        if (event.isPaused() && isMenuLocked()) {
            event.setCanceled(true);
            Minecraft.getInstance().getSoundManager().resume();
        }
    }

    @SubscribeEvent
    public static void onRenderPre(ScreenEvent.Render.Pre event) {
        // Меню ESC у нас кастомное (OldPauseScreen), поэтому проверяем оба варианта.
        if (!isPauseScreen(event.getScreen())) {
            return;
        }

        Screen screen = event.getScreen();

        boolean locked = isMenuLocked();
        for (GuiEventListener listener : screen.children()) {
            if (listener instanceof AbstractWidget widget && isExitButton(screen, widget)) {
                widget.active = !locked;
            }
        }
    }

    private static boolean isExitButton(Screen screen, AbstractWidget widget) {
        if (screen instanceof OldPauseScreen pauseScreen && pauseScreen.isExitButton(widget)) {
            return true;
        }

        Component message = widget.getMessage();
        if (message.getContents() instanceof TranslatableContents contents) {
            String key = contents.getKey();
            if (key.equals("menu.returnToMenu") || key.equals("menu.disconnect")) {
                return true;
            }
        }

        // Кастомное меню (OldPauseScreen) использует обычный текст,
        // поэтому дополнительно ищем кнопку выхода по подписи.
        String text = message.getString().toLowerCase(Locale.ROOT);
        return text.contains("quit")
                || text.contains("exit")
                || text.contains("disconnect")
                || text.contains("выйти")
                || text.contains("выход");
    }
}
