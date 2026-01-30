package pl.fanox.simpleeconomy.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import pl.fanox.simpleeconomy.SimpleEconomy;
import pl.fanox.simpleeconomy.item.CoinItem;

/** Mod items and their registry entries. */
public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Registries.ITEM, SimpleEconomy.MOD_ID);

        public static final DeferredHolder<Item, Item> COIN = ITEMS.register(
                        "coin",
            () -> new CoinItem(new Item.Properties().stacksTo(99))
        );

    public static final DeferredHolder<Item, BlockItem> MARKET = ITEMS.register(
            "market",
            () -> new BlockItem(ModBlocks.MARKET.get(), new Item.Properties())
    );

        public static final DeferredHolder<Item, BlockItem> PAYMENT_BUTTON = ITEMS.register(
            "payment_button",
            () -> new BlockItem(ModBlocks.PAYMENT_BUTTON.get(), new Item.Properties())
        );

    public static final DeferredHolder<Item, BlockItem> SELL_CHEST = ITEMS.register(
            "sell_chest",
            () -> new BlockItem(ModBlocks.SELL_CHEST.get(), new Item.Properties())
    );
}
