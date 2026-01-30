package pl.fanox.simpleeconomy.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import pl.fanox.simpleeconomy.SimpleEconomy;
import pl.fanox.simpleeconomy.block.entity.MarketBlockEntity;
import pl.fanox.simpleeconomy.block.entity.PaymentButtonBlockEntity;
import pl.fanox.simpleeconomy.block.entity.SellChestBlockEntity;

/** Mod block entities and their registry entries. */
public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, SimpleEconomy.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MarketBlockEntity>> MARKET =
            BLOCK_ENTITIES.register("market",
                    () -> BlockEntityType.Builder.of(
                            MarketBlockEntity::new,
                            ModBlocks.MARKET.get()
                    ).build(null)
            );

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PaymentButtonBlockEntity>> PAYMENT_BUTTON =
            BLOCK_ENTITIES.register("payment_button",
                    () -> BlockEntityType.Builder.of(
                            PaymentButtonBlockEntity::new,
                            ModBlocks.PAYMENT_BUTTON.get()
                    ).build(null)
            );

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SellChestBlockEntity>> SELL_CHEST =
            BLOCK_ENTITIES.register("sell_chest",
                    () -> BlockEntityType.Builder.of(
                            SellChestBlockEntity::new,
                            ModBlocks.SELL_CHEST.get()
                    ).build(null)
            );
}
