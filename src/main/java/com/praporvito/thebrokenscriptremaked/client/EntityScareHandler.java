package com.praporvito.thebrokenscriptremaked.client;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.Random;

@EventBusSubscriber(modid = "thebrokenscriptremaked", value = Dist.CLIENT)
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
    private static int scareCooldown = 0;

    // ЭТОТ МЕТОД ВЫЗЫВАЕШЬ, КОГДА НУЖНО, ЧТОБЫ НАРРАТОР ЗАГОВОРИЛ
    public static void triggerScare() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        if (scareCooldown > 0) return;

        // 30% шанс, что он реально что-то скажет
        if (RANDOM.nextFloat() < 0.3f) {
            String phrase = CREEPY_PHRASES[RANDOM.nextInt(CREEPY_PHRASES.length)];

            allowNarrator = true;
            mc.getNarrator().say(Component.literal(phrase));
            allowNarrator = false;

            scareCooldown = 1200; // 1 минута кулдауна
        }
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (scareCooldown > 0) scareCooldown--;
    }
}