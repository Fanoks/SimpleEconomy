package pl.fanox.simpleeconomy.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;
import pl.fanox.simpleeconomy.menu.MarketMenu;
import pl.fanox.simpleeconomy.menu.PaymentButtonMenu;
import pl.fanox.simpleeconomy.menu.SellChestMenu;

import java.util.function.Supplier;

import static pl.fanox.simpleeconomy.SimpleEconomy.MOD_ID;

/** Container/menu types used by this mod. */
public class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, MOD_ID);

    public static final Supplier<MenuType<MarketMenu>> MARKET =
            MENUS.register("market", () ->
                    IMenuTypeExtension.create(MarketMenu::fromNetwork)
            );

    public static final Supplier<MenuType<PaymentButtonMenu>> PAYMENT_BUTTON =
            MENUS.register("payment_button", () ->
                    IMenuTypeExtension.create(PaymentButtonMenu::fromNetwork)
            );

    public static final Supplier<MenuType<SellChestMenu>> SELL_CHEST =
            MENUS.register("sell_chest", () ->
                    IMenuTypeExtension.create(SellChestMenu::fromNetwork)
            );
}
