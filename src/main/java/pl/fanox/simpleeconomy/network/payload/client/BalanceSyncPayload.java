package pl.fanox.simpleeconomy.network.payload.client;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.SimpleEconomy;

/** Client bound payload: sync player's balance to client cache. */
public record BalanceSyncPayload(long balance) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<BalanceSyncPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(SimpleEconomy.MOD_ID, "balance_sync"));

    public static final StreamCodec<FriendlyByteBuf, BalanceSyncPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buf, payload) -> buf.writeLong(payload.balance),
                    buf -> new BalanceSyncPayload(buf.readLong())
            );

    @Override
    @NotNull
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
