package pl.fanox.simpleeconomy.network;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.network.handler.ClientPayloadHandlers;
import pl.fanox.simpleeconomy.network.handler.ServerPayloadHandlers;
import pl.fanox.simpleeconomy.network.payload.client.BalanceSyncPayload;
import pl.fanox.simpleeconomy.network.payload.client.OpenQuestsScreenPayload;
import pl.fanox.simpleeconomy.network.payload.client.QuestStatusPayload;
import pl.fanox.simpleeconomy.network.payload.server.ConfigurePaymentButtonPayload;
import pl.fanox.simpleeconomy.network.payload.server.RequestQuestStatusPayload;
import pl.fanox.simpleeconomy.network.payload.server.RerollQuestPayload;

/** Registers all custom payloads for this mod. */
public final class NetworkRegistration {
    private NetworkRegistration() {}

    public static void register(@NotNull PayloadRegistrar registrar) {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            registrar.playToClient(
                    BalanceSyncPayload.TYPE,
                    BalanceSyncPayload.STREAM_CODEC,
                    ClientPayloadHandlers::handleBalanceSync
            );

            registrar.playToClient(
                    QuestStatusPayload.TYPE,
                    QuestStatusPayload.STREAM_CODEC,
                    ClientPayloadHandlers::handleQuestStatus
            );

            registrar.playToClient(
                    OpenQuestsScreenPayload.TYPE,
                    OpenQuestsScreenPayload.STREAM_CODEC,
                    ClientPayloadHandlers::handleOpenQuestsScreen
            );
        } else {
            registrar.playToClient(
                    BalanceSyncPayload.TYPE,
                    BalanceSyncPayload.STREAM_CODEC,
                    NetworkRegistration::noopClientbound
            );

            registrar.playToClient(
                    QuestStatusPayload.TYPE,
                    QuestStatusPayload.STREAM_CODEC,
                    NetworkRegistration::noopClientbound
            );

            registrar.playToClient(
                    OpenQuestsScreenPayload.TYPE,
                    OpenQuestsScreenPayload.STREAM_CODEC,
                    NetworkRegistration::noopClientbound
            );
        }

        registrar.playToServer(
                RequestQuestStatusPayload.TYPE,
                RequestQuestStatusPayload.STREAM_CODEC,
                ServerPayloadHandlers::handleRequestQuestStatus
        );

        registrar.playToServer(
                RerollQuestPayload.TYPE,
                RerollQuestPayload.STREAM_CODEC,
                ServerPayloadHandlers::handleRerollQuest
        );

        registrar.playToServer(
                ConfigurePaymentButtonPayload.TYPE,
                ConfigurePaymentButtonPayload.STREAM_CODEC,
                ServerPayloadHandlers::handleConfigurePaymentButton
        );
    }

    private static <T> void noopClientbound(@NotNull T payload, @NotNull IPayloadContext context) {
        // Dedicated server never receives clientbound payloads; keep registration server-safe.
    }
}
