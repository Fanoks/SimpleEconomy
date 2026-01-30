package pl.fanox.simpleeconomy.network;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.network.payload.client.BalanceSyncPayload;

public final class EconomySync {
    private EconomySync() {}

    public static void sync(@NotNull ServerPlayer player, long balance) {
        PacketDistributor.sendToPlayer(
                player,
                new BalanceSyncPayload(balance)
        );
    }
}
