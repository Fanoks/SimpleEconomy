package pl.fanox.simpleeconomy.network;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jetbrains.annotations.NotNull;

public class ModNetworking {

    @SubscribeEvent
    public void registerPayloads(@NotNull RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(NetworkProtocol.VERSION);
        NetworkRegistration.register(registrar);
    }
}
