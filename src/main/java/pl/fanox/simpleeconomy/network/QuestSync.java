package pl.fanox.simpleeconomy.network;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.ServerConfig;
import pl.fanox.simpleeconomy.network.payload.client.OpenQuestsScreenPayload;
import pl.fanox.simpleeconomy.network.payload.client.QuestStatusPayload;
import pl.fanox.simpleeconomy.quests.QuestManager;
import pl.fanox.simpleeconomy.quests.QuestSavedData;

import java.util.ArrayList;
import java.util.List;

public final class QuestSync {
    private QuestSync() {}

    public static void openScreen(@NotNull ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new OpenQuestsScreenPayload());
    }

    public static void sendStatus(@NotNull ServerPlayer player) {
        boolean enabled = QuestManager.questsEnabled();

        long resetEpochMs = 0L;
        if (enabled) {
            resetEpochMs = QuestSavedData.get(player.serverLevel()).getLastResetEpochMs();
        }

        long resetEveryMs = ServerConfig.questsResetMinutes() * 60_000L;

        int wCommon = ServerConfig.questsWeightCommon();
        int wRare = ServerConfig.questsWeightRare();
        int wEpic = ServerConfig.questsWeightEpic();

        List<QuestStatusPayload.Entry> entries = new ArrayList<>();
        int rerollsLeft = 0;
        if (enabled) {
            rerollsLeft = QuestManager.getRerollsLeft(player);
            for (String questId : QuestManager.getActiveQuests(player)) {
                int progress = QuestManager.getProgress(player, questId);
                int target = QuestManager.getTarget(questId);
                long reward = QuestManager.getReward(questId);
                String rarityId = QuestManager.getRarityId(questId);
                boolean completed = QuestManager.isCompleted(player, questId);
                entries.add(new QuestStatusPayload.Entry(questId, rarityId, progress, target, reward, completed));
            }
        }

        PacketDistributor.sendToPlayer(player, new QuestStatusPayload(
            enabled,
            resetEpochMs,
            resetEveryMs,
            rerollsLeft,
            wCommon,
            wRare,
            wEpic,
            entries
        ));
    }
}
