package pl.fanox.simpleeconomy.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.SimpleEconomy;
import pl.fanox.simpleeconomy.client.render.PaymentButtonBlockEntityRenderer;
import pl.fanox.simpleeconomy.client.render.SellChestBlockEntityRenderer;
import pl.fanox.simpleeconomy.client.render.SellChestItemRenderer;
import pl.fanox.simpleeconomy.client.screen.MarketScreen;
import pl.fanox.simpleeconomy.client.screen.PaymentButtonConfigScreen;
import pl.fanox.simpleeconomy.client.screen.SellChestScreen;
import pl.fanox.simpleeconomy.registry.ModBlockEntities;
import pl.fanox.simpleeconomy.registry.ModItems;
import pl.fanox.simpleeconomy.registry.ModMenus;

@EventBusSubscriber(modid = SimpleEconomy.MOD_ID, value = Dist.CLIENT)
public class ClientSetup {
    @SubscribeEvent
    public static void registerScreens(@NotNull RegisterMenuScreensEvent event) {
        event.register(
                ModMenus.MARKET.get(),
                MarketScreen::new
        );

        event.register(
            ModMenus.PAYMENT_BUTTON.get(),
            PaymentButtonConfigScreen::new
        );

        event.register(
            ModMenus.SELL_CHEST.get(),
            SellChestScreen::new
        );
    }

    @SubscribeEvent
    public static void registerBlockEntityRenderers(@NotNull EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.PAYMENT_BUTTON.get(), PaymentButtonBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.SELL_CHEST.get(), SellChestBlockEntityRenderer::new);
    }

    @SubscribeEvent
    public static void registerClientExtensions(@NotNull RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private SellChestItemRenderer renderer;

            @Override
            public net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    var mc = net.minecraft.client.Minecraft.getInstance();
                    renderer = new SellChestItemRenderer(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels());
                }
                return renderer;
            }
        }, ModItems.SELL_CHEST.get());
    }
}
