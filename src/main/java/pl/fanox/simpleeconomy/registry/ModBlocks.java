package pl.fanox.simpleeconomy.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import pl.fanox.simpleeconomy.SimpleEconomy;
import pl.fanox.simpleeconomy.block.MarketBlock;
import pl.fanox.simpleeconomy.block.PaymentButtonBlock;
import pl.fanox.simpleeconomy.block.SellChestBlock;

/** Mod blocks and their registry entries. */
public class ModBlocks {
        public static final DeferredRegister<Block> BLOCKS =
                        DeferredRegister.create(Registries.BLOCK, SimpleEconomy.MOD_ID);

    public static final DeferredHolder<Block, MarketBlock> MARKET =
            BLOCKS.register("market", () ->
                    new MarketBlock(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.WOOD)
                            .strength(2.5f)
                            .noOcclusion()
                    )
            );

    public static final DeferredHolder<Block, PaymentButtonBlock> PAYMENT_BUTTON =
            BLOCKS.register("payment_button", () ->
                    new PaymentButtonBlock(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.STONE)
                            .strength(2.0f)
                    )
            );

    public static final DeferredHolder<Block, SellChestBlock> SELL_CHEST =
            BLOCKS.register("sell_chest", () ->
                    new SellChestBlock(BlockBehaviour.Properties.of()
                            .mapColor(MapColor.WOOD)
                            .strength(2.5f)
                            .sound(SoundType.WOOD)
                            .noOcclusion()
                    )
            );
}
