package pl.fanox.simpleeconomy.api;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.economy.EconomySavedData;
import pl.fanox.simpleeconomy.network.EconomySync;

/** Default implementation backed by {@link EconomySavedData}. */
public final class SimpleEconomyHook implements IEconomyHook {
    @Override
    public long getBalance(@NotNull ServerPlayer player) {
        return EconomySavedData
                .get(player.serverLevel())
                .getBalance(player.getUUID());
    }

    @Override
    public boolean has(@NotNull ServerPlayer player, long amount) {
        return getBalance(player) >= amount;
    }

    @Override
    public boolean withdraw(@NotNull ServerPlayer player, long amount) {
        if (!has(player, amount)) return false;

        EconomySavedData data = EconomySavedData.get(player.serverLevel());
        MinecraftServer server = player.getServer();
        data.addBalance(server, player, -amount);
        EconomySync.sync(player, getBalance(player));
        return true;
    }

    @Override
    public void deposit(@NotNull ServerPlayer player, long amount) {
        EconomySavedData data = EconomySavedData.get(player.serverLevel());
        MinecraftServer server = player.getServer();
        data.addBalance(server, player, amount);
        EconomySync.sync(player, getBalance(player));
    }

    @Override
    public boolean transfer(@NotNull ServerPlayer from, @NotNull ServerPlayer to, long amount) {
        if (!has(from, amount)) return false;

        withdraw(from, amount);
        deposit(to, amount);
        return true;
    }
}
