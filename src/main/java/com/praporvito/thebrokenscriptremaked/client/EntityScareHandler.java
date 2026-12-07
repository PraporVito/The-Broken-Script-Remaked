package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.TheBrokenScriptRemaked;
import com.praporvito.thebrokenscriptremaked.entity.ITbsLookable;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.List;
import java.util.Random;

@EventBusSubscriber(modid = TheBrokenScriptRemaked.MODID, value = Dist.CLIENT)
public class EntityScareHandler {
    public static boolean allowNarrator = false;

    private static final String[] CREEPY_PHRASES = {
            "He is behind you.",
            "Don't look back.",
            "You are not alone.",
            "It's too late.",
            "I see you.",
            "Why are you running?",
            "He is coming."
    };

    private static final Random RANDOM = new Random();
    private static int scareCooldown = 600; // Начальная задержка 30 сек после входа в мир

    public static void triggerScare() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || scareCooldown > 0) return;

        String phrase = CREEPY_PHRASES[RANDOM.nextInt(CREEPY_PHRASES.length)];
        allowNarrator = true;
        try {
            mc.getNarrator().sayNow(Component.literal(phrase));
        } finally {
            allowNarrator = false;
        }
        scareCooldown = 2400 + RANDOM.nextInt(2400); // 2–4 минуты кулдауна
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused()) return;

        if (scareCooldown > 0) {
            scareCooldown--;
            return;
        }

        // Проверяем раз в секунду, есть ли рядом хоррор-сущность (в радиусе 64 блоков)
        if (mc.player.tickCount % 20 != 0) return;

        List<Entity> nearby = mc.level.getEntities(
                mc.player,
                mc.player.getBoundingBox().inflate(64.0D),
                e -> e instanceof ITbsLookable
        );

        if (!nearby.isEmpty() && RANDOM.nextFloat() < 0.15F) {
            triggerScare();
        }
    }
}
