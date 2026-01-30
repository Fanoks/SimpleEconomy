package pl.fanox.simpleeconomy.network.payload.client;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.SimpleEconomy;

/** Client-bound payload: open the quests screen. */
public record OpenQuestsScreenPayload() implements CustomPacketPayload {
    public static final Type<OpenQuestsScreenPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(SimpleEconomy.MOD_ID, "open_quests_screen"));

    public static final StreamCodec<FriendlyByteBuf, OpenQuestsScreenPayload> STREAM_CODEC =
            StreamCodec.of((buf, payload) -> {}, buf -> new OpenQuestsScreenPayload());

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
