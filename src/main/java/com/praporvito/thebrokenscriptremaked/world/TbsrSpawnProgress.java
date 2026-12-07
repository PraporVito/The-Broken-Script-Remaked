package com.praporvito.thebrokenscriptremaked.world;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

public class TbsrSpawnProgress extends SavedData {
    private static final String DATA_NAME = "tbsr_spawn_progress";

    public long bobickNextDay = -1;
    public long integrityNextDay = -1;
    public long tseNextDay = -1;

    public static TbsrSpawnProgress get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
                new Factory<>(TbsrSpawnProgress::new, TbsrSpawnProgress::load, DataFixTypes.LEVEL),
                DATA_NAME
        );
    }

    public static TbsrSpawnProgress load(CompoundTag tag, HolderLookup.Provider registries) {
        TbsrSpawnProgress data = new TbsrSpawnProgress();
        data.bobickNextDay = tag.contains("BobickNextDay") ? tag.getLong("BobickNextDay") : -1;
        data.integrityNextDay = tag.contains("IntegrityNextDay") ? tag.getLong("IntegrityNextDay") : -1;
        data.tseNextDay = tag.contains("TseNextDay") ? tag.getLong("TseNextDay") : -1;
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("BobickNextDay", bobickNextDay);
        tag.putLong("IntegrityNextDay", integrityNextDay);
        tag.putLong("TseNextDay", tseNextDay);
        return tag;
    }
}
