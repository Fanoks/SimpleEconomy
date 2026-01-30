package pl.fanox.simpleeconomy.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.client.screen.QuestsScreen;
import pl.fanox.simpleeconomy.network.payload.server.RequestQuestStatusPayload;

public final class Keybinds {
    private Keybinds() {}

    private static KeyMapping openQuests;

    public static void registerKeyMappings(@NotNull RegisterKeyMappingsEvent event) {
        openQuests = new KeyMapping(
                "key.simpleeconomy.open_quests",
                InputConstants.Type.KEYSYM,
                InputConstants.KEY_B,
                "key.categories.simpleeconomy"
        );
        event.register(openQuests);
    }

    @SubscribeEvent
    public static void onClientTick(@NotNull ClientTickEvent.Post event) {
        if (openQuests == null) return;
        if (!openQuests.consumeClick()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        mc.setScreen(new QuestsScreen());
        PacketDistributor.sendToServer(new RequestQuestStatusPayload());
    }
}
