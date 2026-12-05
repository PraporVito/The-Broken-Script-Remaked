package com.praporvito.thebrokenscriptremaked.world;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Персистентный прогресс появления Михаила:
 * phase 0 — обычный (ежедневный шанс 50%),
 * phase 1 — ждём спавна повреждённого,
 * phase 2 — ждём corrupted через 3 дня после повреждённого,
 * phase 3 — цепочка завершена.
 */
public class MikhailProgress extends SavedData {
    public static final String DATA_NAME = "tbs_mikhail_progress";

    public int phase = 0;
    public long normalSpawnDay = -1L;
    public long damagedSpawnDay = -1L;
    public boolean normalSpawned = false;
    public long lastProcessedDay = -1L;

    public static final SavedData.Factory<MikhailProgress> FACTORY =
            new SavedData.Factory<>(MikhailProgress::new, (tag, provider) -> load(tag));

    public static MikhailProgress get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, DATA_NAME);
    }

    public static MikhailProgress load(CompoundTag tag) {
        MikhailProgress data = new MikhailProgress();
        data.phase = tag.getInt("Phase");
        data.normalSpawnDay = tag.getLong("NormalSpawnDay");
        data.damagedSpawnDay = tag.getLong("DamagedSpawnDay");
        data.normalSpawned = tag.getBoolean("NormalSpawned");
        data.lastProcessedDay = tag.getLong("LastProcessedDay");
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("Phase", this.phase);
        tag.putLong("NormalSpawnDay", this.normalSpawnDay);
        tag.putLong("DamagedSpawnDay", this.damagedSpawnDay);
        tag.putBoolean("NormalSpawned", this.normalSpawned);
        tag.putLong("LastProcessedDay", this.lastProcessedDay);
        return tag;
    }
}
