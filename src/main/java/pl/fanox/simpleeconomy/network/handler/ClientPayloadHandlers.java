package pl.fanox.simpleeconomy.network.handler;

import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.client.ClientEconomyData;
import pl.fanox.simpleeconomy.client.ClientQuestData;
import pl.fanox.simpleeconomy.client.screen.QuestsScreen;
import pl.fanox.simpleeconomy.network.payload.client.BalanceSyncPayload;
import pl.fanox.simpleeconomy.network.payload.client.OpenQuestsScreenPayload;
import pl.fanox.simpleeconomy.network.payload.client.QuestStatusPayload;

import net.minecraft.client.Minecraft;

public final class ClientPayloadHandlers {
    private ClientPayloadHandlers() {}

    public static void handleBalanceSync(@NotNull BalanceSyncPayload payload, @NotNull IPayloadContext context) {
        context.enqueueWork(() -> ClientEconomyData.setBalance(payload.balance()));
    }

    public static void handleQuestStatus(@NotNull QuestStatusPayload payload, @NotNull IPayloadContext context) {
        context.enqueueWork(() -> ClientQuestData.set(payload));
    }

    public static void handleOpenQuestsScreen(@NotNull OpenQuestsScreenPayload payload, @NotNull IPayloadContext context) {
        context.enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            mc.setScreen(new QuestsScreen());
        });
    }
}
