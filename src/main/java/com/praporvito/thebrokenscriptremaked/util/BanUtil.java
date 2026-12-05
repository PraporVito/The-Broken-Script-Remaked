package com.praporvito.thebrokenscriptremaked.util;

import com.mojang.authlib.GameProfile;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.UserBanList;
import net.minecraft.server.players.UserBanListEntry;

import java.util.Date;

public final class BanUtil {
    private BanUtil() {}

    public static void permanentlyBan(ServerPlayer player, String reason) {
        if (player == null) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;

        GameProfile profile = player.getGameProfile();
        UserBanList banList = server.getPlayerList().getBans();

        UserBanListEntry entry = new UserBanListEntry(
                profile,
                new Date(),     // created
                "Integrity",    // source
                null,           // expires (null = навсегда)
                reason          // reason
        );

        banList.add(entry);
        try {
            banList.save();
            System.out.println("[Integrity] Игрок " + profile.getName() + " успешно забанен навсегда.");
        } catch (Exception e) {
            System.err.println("[Integrity] ОШИБКА СОХРАНЕНИЯ БАНА ДЛЯ " + profile.getName() + ": " + e.getMessage());
        }

        // 🚨 ЗДЕСЬ БОЛЬШЕ НЕТ disconnect. Игрок остается в игре, пока клиент обрабатывает краш.
    }
}