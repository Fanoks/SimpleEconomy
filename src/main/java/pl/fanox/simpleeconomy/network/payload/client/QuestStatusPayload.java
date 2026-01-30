package pl.fanox.simpleeconomy.network.payload.client;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.SimpleEconomy;

import java.util.ArrayList;
import java.util.List;

/** Client-bound payload: send current quest status for the player. */
public record QuestStatusPayload(
        boolean questsEnabled,
        long resetEpochMs,
        long resetEveryMs,
    int rerollsLeft,
    int weightCommon,
    int weightRare,
    int weightEpic,
        List<Entry> quests
) implements CustomPacketPayload {
    public record Entry(String questId, String rarityId, int progress, int target, long reward, boolean completed) {}

    public static final Type<QuestStatusPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(SimpleEconomy.MOD_ID, "quest_status"));

    public static final StreamCodec<FriendlyByteBuf, QuestStatusPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeBoolean(payload.questsEnabled);
                buf.writeLong(payload.resetEpochMs);
                buf.writeLong(payload.resetEveryMs);
                buf.writeVarInt(payload.rerollsLeft);
                buf.writeVarInt(payload.weightCommon);
                buf.writeVarInt(payload.weightRare);
                buf.writeVarInt(payload.weightEpic);

                buf.writeVarInt(payload.quests.size());
                for (Entry e : payload.quests) {
                    buf.writeUtf(e.questId());
                    buf.writeUtf(e.rarityId());
                    buf.writeVarInt(e.progress());
                    buf.writeVarInt(e.target());
                    buf.writeLong(e.reward());
                    buf.writeBoolean(e.completed());
                }
            },
            buf -> {
                boolean enabled = buf.readBoolean();
                long resetEpochMs = buf.readLong();
                long resetEveryMs = buf.readLong();
                int rerollsLeft = buf.readVarInt();
                int weightCommon = buf.readVarInt();
                int weightRare = buf.readVarInt();
                int weightEpic = buf.readVarInt();

                int count = buf.readVarInt();
                List<Entry> entries = new ArrayList<>(Math.max(0, count));
                for (int i = 0; i < count; i++) {
                    String id = buf.readUtf();
                    String rarityId = buf.readUtf();
                    int progress = buf.readVarInt();
                    int target = buf.readVarInt();
                    long reward = buf.readLong();
                    boolean completed = buf.readBoolean();
                    entries.add(new Entry(id, rarityId, progress, target, reward, completed));
                }

                return new QuestStatusPayload(enabled, resetEpochMs, resetEveryMs, rerollsLeft, weightCommon, weightRare, weightEpic, entries);
            }
    );

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
