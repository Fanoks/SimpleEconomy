package pl.fanox.simpleeconomy.api;

import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

/** Economy operations used by blocks, commands, etc. */
public interface IEconomyHook {
    long getBalance(@NotNull ServerPlayer player);

    boolean has(@NotNull ServerPlayer player, long amount);

    boolean withdraw(@NotNull ServerPlayer player, long amount);

    void deposit(@NotNull ServerPlayer player, long amount);

    boolean transfer(@NotNull ServerPlayer from, @NotNull ServerPlayer to, long amount);
}
