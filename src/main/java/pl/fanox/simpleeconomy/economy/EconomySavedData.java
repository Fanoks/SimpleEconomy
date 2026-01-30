package pl.fanox.simpleeconomy.economy;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import pl.fanox.simpleeconomy.scoreboard.EconomyScoreboard;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class EconomySavedData extends SavedData {
    private static final String NAME = "economySavedData";
    private final Map<UUID, Long> balances = new HashMap<>();

    // Public API

    public long getBalance(@NotNull UUID uuid) {
        return balances.getOrDefault(uuid, 0L);
    }

    public void setBalance(@NotNull UUID uuid, long value) {
        balances.put(uuid, value);
        setDirty();
    }

    public void addBalance(@NotNull UUID uuid, long amount) {
        setBalance(uuid, getBalance(uuid) + amount);
    }

    public void setBalance(@Nullable MinecraftServer server, @NotNull ServerPlayer player, long value) {
        setBalance(player.getUUID(), value);
        if (server != null) {
            EconomyScoreboard.update(server, player, value);
        }
    }

    public void addBalance(@Nullable MinecraftServer server, @NotNull ServerPlayer player, long amount) {
        long newBalance = getBalance(player.getUUID()) + amount;
        setBalance(server, player, newBalance);
    }

    // Persistence

    @Override
    @NotNull
    public CompoundTag save(CompoundTag tag, @NotNull HolderLookup.Provider provider) {
        CompoundTag balanceTag = new CompoundTag();

        balances.forEach((uuid, balance) -> balanceTag.putLong(uuid.toString(), balance));

        tag.put("Balances", balanceTag);
        return tag;
    }

    public static EconomySavedData load(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider provider) {
        EconomySavedData data = new EconomySavedData();
        CompoundTag balanceTag = tag.getCompound("Balances");

        for (String key : balanceTag.getAllKeys()) {
            data.balances.put(UUID.fromString(key), balanceTag.getLong(key));
        }

        return data;
    }

    public static Factory<EconomySavedData> factory() {
        return new Factory<>(
                EconomySavedData::new,
                EconomySavedData::load,
                null
        );
    }

    @NotNull
    public static EconomySavedData get(@NotNull ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                factory(),
                NAME
        );
    }
}
