package pl.fanox.simpleeconomy.client;

import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.network.payload.client.QuestStatusPayload;

import java.util.Collections;
import java.util.List;

public final class ClientQuestData {
    private ClientQuestData() {}

    private static volatile boolean hasData = false;
    private static volatile boolean questsEnabled = false;
    private static volatile long resetEpochMs = 0L;
    private static volatile long resetEveryMs = 0L;
    private static volatile int rerollsLeft = 0;
    private static volatile int weightCommon = 0;
    private static volatile int weightRare = 0;
    private static volatile int weightEpic = 0;
    private static volatile List<QuestStatusPayload.Entry> quests = List.of();

    public static void set(@NotNull QuestStatusPayload payload) {
        hasData = true;
        questsEnabled = payload.questsEnabled();
        resetEpochMs = payload.resetEpochMs();
        resetEveryMs = payload.resetEveryMs();
        rerollsLeft = payload.rerollsLeft();
        weightCommon = payload.weightCommon();
        weightRare = payload.weightRare();
        weightEpic = payload.weightEpic();
        quests = Collections.unmodifiableList(payload.quests());
    }

    public static boolean hasData() {
        return hasData;
    }

    public static boolean isQuestsEnabled() {
        return questsEnabled;
    }

    public static long getResetEpochMs() {
        return resetEpochMs;
    }

    public static long getResetEveryMs() {
        return resetEveryMs;
    }

    public static int getRerollsLeft() {
        return rerollsLeft;
    }

    public static int getWeightCommon() {
        return weightCommon;
    }

    public static int getWeightRare() {
        return weightRare;
    }

    public static int getWeightEpic() {
        return weightEpic;
    }

    public static @NotNull List<QuestStatusPayload.Entry> getQuests() {
        return quests;
    }
}
