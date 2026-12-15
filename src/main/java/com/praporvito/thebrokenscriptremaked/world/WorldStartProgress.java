package com.praporvito.thebrokenscriptremaked.world;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Tracks one-time world-start events.
 */
public class WorldStartProgress extends SavedData {
    private static final String DATA_NAME = "tbs_world_start_progress";

    public boolean noWayOutChestSpawned = false;

    public static WorldStartProgress get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
                new Factory<>(WorldStartProgress::new, WorldStartProgress::load, DataFixTypes.LEVEL),
                DATA_NAME
        );
    }

    public static WorldStartProgress load(CompoundTag tag, HolderLookup.Provider registries) {
        WorldStartProgress data = new WorldStartProgress();
        data.noWayOutChestSpawned = tag.getBoolean("NoWayOutChestSpawned");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean("NoWayOutChestSpawned", noWayOutChestSpawned);
        return tag;
    }
}
