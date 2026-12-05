package com.praporvito.thebrokenscriptremaked.entity;

import net.minecraft.world.entity.player.Player;

public interface ITbsLookable {
    void onPlayerLookedAt(Player player, boolean isDirectLook);
}