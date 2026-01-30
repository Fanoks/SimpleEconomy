package pl.fanox.simpleeconomy;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.client.config.SimpleEconomyConfigScreen;
import pl.fanox.simpleeconomy.client.Keybinds;

/** Client-only initialization. Must only be called on {@code Dist.CLIENT}. */
public final class SimpleEconomyClient {
    private SimpleEconomyClient() {}

    public static void init(@NotNull IEventBus modEventBus, @NotNull ModContainer container) {
        // Allows NeoForge to create a config screen for this mod's configs.
        // The config screen is accessed by going to the Mods screen > clicking on your mod > clicking on config.
        // Do not forget to add translations for your config options to the en_us.json file.
        container.registerExtensionPoint(IConfigScreenFactory.class, SimpleEconomyConfigScreen::new);

        modEventBus.addListener(Keybinds::registerKeyMappings);
        NeoForge.EVENT_BUS.addListener(Keybinds::onClientTick);
    }
}
