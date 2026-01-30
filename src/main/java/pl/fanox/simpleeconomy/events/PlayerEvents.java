package pl.fanox.simpleeconomy.events;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.block.entity.MarketBlockEntity;
import pl.fanox.simpleeconomy.network.EconomySync;
import pl.fanox.simpleeconomy.economy.EconomySavedData;
import pl.fanox.simpleeconomy.registry.ModBlocks;
import pl.fanox.simpleeconomy.scoreboard.EconomyScoreboard;
import pl.fanox.simpleeconomy.quests.QuestManager;

public class PlayerEvents {
    @SubscribeEvent
    public void onJoin(@NotNull PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        // Make sure the player has quests assigned for the current reset window.
        QuestManager.ensureAssigned(player);

        EconomySavedData data = EconomySavedData.get(player.serverLevel());
        long balance = data.getBalance(player.getUUID());
        EconomySync.sync(player, balance);

        MinecraftServer server = player.getServer();
        if (server != null) {
            EconomyScoreboard.update(server, player, balance);
        }
    }

    @SubscribeEvent
    public void onLivingDeath(@NotNull LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer)) return;
        if (!(event.getEntity() instanceof net.minecraft.world.entity.LivingEntity killed)) return;
        QuestManager.onHostileKilled(killer, killed);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onBlockBreak(@NotNull BlockEvent.BreakEvent event) {
        // BreakEvent is server-side for real breaks, but avoid relying on ServerPlayer-only.
        var player = event.getPlayer();
        if (player == null) return;

        // Protect Market blocks: only admin/creative/owner can destroy.
        if (event.getState().is(ModBlocks.MARKET.get())) {
            boolean allowed = player.isCreative();

            if (!allowed && player instanceof ServerPlayer serverPlayer) {
                // Treat only true server operators as "admin" to avoid granting bypass too broadly.
                allowed = serverPlayer.hasPermissions(4);
            }

            if (!allowed) {
                var be = player.level().getBlockEntity(event.getPos());
                if (be instanceof MarketBlockEntity market) {
                    allowed = market.isOwner(player);
                }
            }

            if (!allowed) {
                event.setCanceled(true);
                player.displayClientMessage(Component.translatable("message.simpleeconomy.market.break_denied"), true);
                return;
            }
        }

        if (player instanceof ServerPlayer serverPlayer) {
            QuestManager.onBlockBroken(serverPlayer, event.getState());
        }
    }

    @SubscribeEvent
    public void onBlockPlace(@NotNull BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        QuestManager.onBlockPlaced(player, event.getPlacedBlock());
    }

    @SubscribeEvent
    public void onItemCrafted(@NotNull PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        QuestManager.onItemCrafted(player, event.getCrafting());
    }
}
