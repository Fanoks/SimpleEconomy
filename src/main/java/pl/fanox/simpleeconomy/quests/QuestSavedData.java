package pl.fanox.simpleeconomy.quests;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class QuestSavedData extends SavedData {
    private static final String NAME = "simpleeconomyQuestData";

    private long lastResetEpochMs = 0L;
    private final Map<UUID, CompoundTag> playerData = new HashMap<>();

    public long getLastResetEpochMs() {
        return lastResetEpochMs;
    }

    public void setLastResetEpochMs(long lastResetEpochMs) {
        this.lastResetEpochMs = lastResetEpochMs;
        setDirty();
    }

    @NotNull
    public CompoundTag getOrCreatePlayer(@NotNull UUID uuid) {
        return playerData.computeIfAbsent(uuid, u -> new CompoundTag());
    }

    public void clearAllProgress() {
        playerData.clear();
        setDirty();
    }

    @Override
    @NotNull
    public CompoundTag save(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider provider) {
        tag.putLong("LastResetEpochMs", lastResetEpochMs);

        CompoundTag players = new CompoundTag();
        for (Map.Entry<UUID, CompoundTag> e : playerData.entrySet()) {
            players.put(e.getKey().toString(), e.getValue());
        }

        tag.put("Players", players);
        return tag;
    }

    @NotNull
    public static QuestSavedData load(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider provider) {
        QuestSavedData data = new QuestSavedData();
        data.lastResetEpochMs = tag.getLong("LastResetEpochMs");

        CompoundTag players = tag.getCompound("Players");
        for (String key : players.getAllKeys()) {
            try {
                UUID uuid = UUID.fromString(key);
                data.playerData.put(uuid, players.getCompound(key));
            } catch (IllegalArgumentException ignored) {
                // ignore invalid UUID keys
            }
        }

        return data;
    }

    public static Factory<QuestSavedData> factory() {
        return new Factory<>(QuestSavedData::new, QuestSavedData::load, null);
    }

    @NotNull
    public static QuestSavedData get(@NotNull ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(factory(), NAME);
    }
}
