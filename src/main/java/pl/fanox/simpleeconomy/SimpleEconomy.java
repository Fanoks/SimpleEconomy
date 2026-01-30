package pl.fanox.simpleeconomy;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.api.SimpleEconomyAPI;
import pl.fanox.simpleeconomy.api.SimpleEconomyHook;
import pl.fanox.simpleeconomy.events.CommandEvents;
import pl.fanox.simpleeconomy.events.PlayerEvents;
import pl.fanox.simpleeconomy.events.ServerEvents;
import pl.fanox.simpleeconomy.network.ModNetworking;
import pl.fanox.simpleeconomy.registry.*;

@Mod(SimpleEconomy.MOD_ID)
public class SimpleEconomy {
    public static final String MOD_ID = "simpleeconomy";
    public static final Logger LOGGER = LogUtils.getLogger();

    public SimpleEconomy(@NotNull IEventBus modEventBus, @NotNull ModContainer modContainer) {
        SimpleEconomyAPI.ECONOMY = new SimpleEconomyHook();

        // Game/runtime events
        NeoForge.EVENT_BUS.register(new PlayerEvents());
        NeoForge.EVENT_BUS.register(new CommandEvents());
        NeoForge.EVENT_BUS.register(new ServerEvents());

        // Mod event bus (registries, networking, etc.)
        modEventBus.register(new ModNetworking());

        ModBlocks.BLOCKS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);

        ModItems.ITEMS.register(modEventBus);

        ModCreativeTabs.TABS.register(modEventBus);

        ModMenus.MENUS.register(modEventBus);

        // Register config spec so NeoForge can load/save it.
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        modContainer.registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);

        // Client-only init (config GUI, keybinds). Must not run on dedicated server.
        if (FMLEnvironment.dist == Dist.CLIENT) {
            SimpleEconomyClient.init(modEventBus, modContainer);
        }
    }
}
