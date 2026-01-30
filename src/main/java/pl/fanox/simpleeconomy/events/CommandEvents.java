package pl.fanox.simpleeconomy.events;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.commands.EconomyCommands;

/** Wires command registration to Brigadier. */
public class CommandEvents {
    @SubscribeEvent
    public void onRegisterCommands(@NotNull RegisterCommandsEvent event) {
        EconomyCommands.register(event.getDispatcher());
    }
}
