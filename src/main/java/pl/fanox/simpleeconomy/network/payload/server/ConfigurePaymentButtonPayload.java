package pl.fanox.simpleeconomy.network.payload.server;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.SimpleEconomy;

import java.util.UUID;

/** Server-bound payload: configure a Payment Button (target/amount/label). */
public record ConfigurePaymentButtonPayload(
        BlockPos pos,
        boolean hasTarget,
        UUID target,
        long amount,
        String label
) implements CustomPacketPayload {
    public static final Type<ConfigurePaymentButtonPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(SimpleEconomy.MOD_ID, "configure_payment_button"));

    public static final StreamCodec<FriendlyByteBuf, ConfigurePaymentButtonPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeBlockPos(payload.pos());
                buf.writeBoolean(payload.hasTarget());
                if (payload.hasTarget()) {
                    buf.writeUUID(payload.target());
                }
                buf.writeLong(payload.amount());
                buf.writeUtf(payload.label(), 64);
            },
            buf -> {
                BlockPos pos = buf.readBlockPos();
                boolean hasTarget = buf.readBoolean();
                UUID target = hasTarget ? buf.readUUID() : new UUID(0L, 0L);
                long amount = buf.readLong();
                String label = buf.readUtf(64);
                return new ConfigurePaymentButtonPayload(pos, hasTarget, target, amount, label);
            }
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
