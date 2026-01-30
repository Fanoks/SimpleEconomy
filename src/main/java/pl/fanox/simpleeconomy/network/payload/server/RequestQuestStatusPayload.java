package pl.fanox.simpleeconomy.network.payload.server;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.SimpleEconomy;

/** Server-bound payload: request current quest status for the sending player. */
public record RequestQuestStatusPayload() implements CustomPacketPayload {
    public static final Type<RequestQuestStatusPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(SimpleEconomy.MOD_ID, "request_quest_status"));

    public static final StreamCodec<FriendlyByteBuf, RequestQuestStatusPayload> STREAM_CODEC =
            StreamCodec.of((buf, payload) -> {}, buf -> new RequestQuestStatusPayload());

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
