package com.praporvito.thebrokenscriptremaked.client;

import com.praporvito.thebrokenscriptremaked.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = "thebrokenscriptremaked", value = Dist.CLIENT)
public class HorrorMusicSystem {
    private static int fakeoutTimer = -1;
    private static SimpleSoundInstance currentCustomMusic = null;
    private static int cooldown = 0;

    // ЭТОТ МЕТОД ТЫ ВЫЗЫВАЕШЬ ИЗ ФАЙЛА СПАВНА
    public static void triggerSpawnMusic() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        // Если музыка уже играет или идет кулдаун — ничего не делаем
        if (currentCustomMusic != null || cooldown > 0) return;

        // 50% шанс, что это будет обманка (оборвется через 5 сек)
        boolean isFakeout = mc.level.random.nextFloat() < 0.5F;

        playRandomMusic(mc, isFakeout);
        cooldown = 6000; // 5 минут тишины после любого трека
    }

    // ЭТОТ МЕТОД ВЫЗЫВАЕШЬ, ЕСЛИ ХОЧЕШЬ ПРОСТО "ПУГАЛКУ" БЕЗ СПАВНА
    public static void triggerFakeMusic() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        if (currentCustomMusic != null) return; // не перебиваем текущую

        playRandomMusic(mc, true); // Принудительная обманка
        cooldown = 6000;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused()) return;

        if (cooldown > 0) cooldown--;

        if (fakeoutTimer > 0) {
            fakeoutTimer--;
            if (fakeoutTimer == 0) {
                if (currentCustomMusic != null) {
                    mc.getSoundManager().stop(currentCustomMusic);
                    currentCustomMusic = null;
                }
                fakeoutTimer = -1;
            }
        }
    }

    private static void playRandomMusic(Minecraft mc, boolean isFakeout) {
        if (currentCustomMusic != null) {
            mc.getSoundManager().stop(currentCustomMusic);
        }

        SoundEvent selectedTrack = ModSounds.MENU_MUSIC.get();
        currentCustomMusic = SimpleSoundInstance.forMusic(selectedTrack);
        mc.getSoundManager().play(currentCustomMusic);

        if (isFakeout) {
            fakeoutTimer = 100; // Обманка (оборвется через 5 сек)
        } else {
            fakeoutTimer = -1; // Играет до конца
        }
    }
}