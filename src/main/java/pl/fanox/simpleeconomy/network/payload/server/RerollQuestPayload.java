package pl.fanox.simpleeconomy.network.payload.server;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.SimpleEconomy;

/** Server-bound payload: request a reroll (redraw) for a specific active quest. */
public record RerollQuestPayload(String questId) implements CustomPacketPayload {
    public static final Type<RerollQuestPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(SimpleEconomy.MOD_ID, "reroll_quest"));

    public static final StreamCodec<FriendlyByteBuf, RerollQuestPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeUtf(payload.questId()),
            buf -> new RerollQuestPayload(buf.readUtf())
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
