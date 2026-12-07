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
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.util.Locale;

@EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID, value = Dist.CLIENT)
public final class EventMenuHandler {
    private static boolean cachedTseNear = false;

    private EventMenuHandler() {}

    public static boolean isMenuLocked() {
        return IntegrityWeakClientHandler.isEventActive()
                || MikhailClientController.isActive()
                || TheBrokenScriptRemaked.ClientEvents.isBobickChasing()
                || TheBrokenScriptRemaked.ClientEvents.isIntegrityBossNear()
                || TheBrokenScriptRemaked.ClientEvents.isIntegrityMonsterNear()
                || cachedTseNear;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            cachedTseNear = false;
            return;
        }
        if (mc.player.tickCount % 10 != 0) return;

        boolean found = false;
        for (Entity entity : mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(128.0))) {
            if (entity instanceof TseOverhaulEntity) {
                found = true;
                break;
            }
        }
        cachedTseNear = found;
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
        Screen screen = event.getScreen();
        if (!isPauseScreen(screen)) return;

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

        String text = message.getString().toLowerCase(Locale.ROOT);
        return text.contains("quit")
                || text.contains("exit")
                || text.contains("disconnect")
                || text.contains("выйти")
                || text.contains("выход");
    }
}
