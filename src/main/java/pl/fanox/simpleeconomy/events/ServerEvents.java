package pl.fanox.simpleeconomy.events;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.NotNull;
import net.minecraft.tags.BlockTags;
import pl.fanox.simpleeconomy.SimpleEconomy;
import pl.fanox.simpleeconomy.registry.ModBlocks;
import pl.fanox.simpleeconomy.quests.QuestConfigFileLoader;
import pl.fanox.simpleeconomy.scoreboard.EconomyScoreboard;
import pl.fanox.simpleeconomy.quests.QuestDefinitionsReloadListener;
import pl.fanox.simpleeconomy.quests.QuestPoolsReloadListener;
import pl.fanox.simpleeconomy.quests.QuestManager;

/** Server lifecycle hooks. */
public class ServerEvents {
    @SubscribeEvent
    public void onAddReloadListeners(@NotNull AddReloadListenerEvent event) {
        event.addListener(new QuestDefinitionsReloadListener());
        event.addListener(new QuestPoolsReloadListener());
    }

    @SubscribeEvent
    public void onServerStart(@NotNull ServerStartingEvent event) {
        EconomyScoreboard.setup(event.getServer());
        QuestConfigFileLoader.reloadIfEnabled();

        boolean axe = ModBlocks.MARKET.get().defaultBlockState().is(BlockTags.MINEABLE_WITH_AXE);
        SimpleEconomy.LOGGER.info("[SimpleEconomy] Market mineable with axe tag = {}", axe);
    }

    @SubscribeEvent
    public void onServerTick(@NotNull ServerTickEvent.Post event) {
        QuestManager.serverTick(event.getServer());
    }

    @SubscribeEvent
    public void onExplosionDetonate(@NotNull ExplosionEvent.Detonate event) {
        // Protect market blocks from non-player destruction (TNT/creepers/etc.).
        event.getAffectedBlocks().removeIf(pos -> event.getLevel().getBlockState(pos).getBlock() == ModBlocks.MARKET.get());
    }
}
