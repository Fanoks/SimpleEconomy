package pl.fanox.simpleeconomy.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import pl.fanox.simpleeconomy.SimpleEconomy;

/** Creative tabs for this mod. */
public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SimpleEconomy.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> SIMPLE_ECONOMY = TABS.register(
            "simpleeconomy",
            () -> CreativeModeTab.builder()
                .title(Component.translatable("creativetab.simpleeconomy"))
                    .icon(() -> ModItems.COIN.get().getDefaultInstance())
                    .displayItems(((parameters, output) -> {
                        output.accept(ModItems.COIN.get());
                        output.accept(ModItems.MARKET.get());
                        output.accept(ModItems.PAYMENT_BUTTON.get());
                        output.accept(ModItems.SELL_CHEST.get());
                    }))
                    .build()
    );
}
