package pl.fanox.simpleeconomy.network.handler;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.block.entity.PaymentButtonBlockEntity;
import pl.fanox.simpleeconomy.network.QuestSync;
import pl.fanox.simpleeconomy.network.payload.server.ConfigurePaymentButtonPayload;
import pl.fanox.simpleeconomy.network.payload.server.RequestQuestStatusPayload;
import pl.fanox.simpleeconomy.network.payload.server.RerollQuestPayload;
import pl.fanox.simpleeconomy.quests.QuestManager;

public final class ServerPayloadHandlers {
    private ServerPayloadHandlers() {}

    private static void markBlockEntityUpdated(@NotNull PaymentButtonBlockEntity be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        var pos = be.getBlockPos();
        var state = level.getBlockState(pos);
        level.sendBlockUpdated(pos, state, state, 3);
        level.blockEntityChanged(pos);
    }

    public static void handleRequestQuestStatus(@NotNull RequestQuestStatusPayload payload, @NotNull IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            QuestSync.sendStatus(player);
        });
    }

    public static void handleRerollQuest(@NotNull RerollQuestPayload payload, @NotNull IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }

            QuestManager.rerollQuest(player, payload.questId());
            QuestSync.sendStatus(player);
        });
    }

    public static void handleConfigurePaymentButton(@NotNull ConfigurePaymentButtonPayload payload, @NotNull IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }

            var level = player.level();
            if (!(level.getBlockEntity(payload.pos()) instanceof PaymentButtonBlockEntity be)) {
                return;
            }

            if (!be.canConfigure(player)) {
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                        "command.simpleeconomy.paybutton.not_owner"
                ), true);
                return;
            }

            long amount = Math.max(0L, payload.amount());

            // Amount/label can always be updated; target is optional.
            be.setAmount(amount);

            if (payload.hasTarget()) {
                if (PaymentButtonBlockEntity.ZERO_UUID.equals(payload.target())) {
                    be.setTargetServer();
                } else {
                    var targetPlayer = player.getServer().getPlayerList().getPlayer(payload.target());
                    if (targetPlayer == null) {
                        player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                                "message.simpleeconomy.paybutton.target_offline"
                        ), true);
                        return;
                    }
                    be.setTargetPlayer(targetPlayer);
                }
            }

            be.setLabel(payload.label());
            be.setChanged();
            markBlockEntityUpdated(be);

            player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                    "message.simpleeconomy.paybutton.saved"
            ), true);
        });
    }
}
