package pl.fanox.simpleeconomy.item;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import net.minecraft.world.InteractionResult;
import pl.fanox.simpleeconomy.api.IEconomyHook;
import pl.fanox.simpleeconomy.api.SimpleEconomyAPI;
import pl.fanox.simpleeconomy.fraud.CoinDepositGuard;
import pl.fanox.simpleeconomy.scoreboard.MoneyFormatter;

public class CoinItem extends Item {
    public CoinItem(Properties properties) {
        super(properties);
    }

    @Override
    @NotNull
    public InteractionResult useOn(@NotNull UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        if (!(context.getPlayer() instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.PASS;
        }

        ItemStack stack = context.getItemInHand();
        return depositAll(level, serverPlayer, stack) ? InteractionResult.CONSUME : InteractionResult.PASS;
    }

    @Override
    @NotNull
    public InteractionResultHolder<ItemStack> use(
            @NotNull Level level,
            @NotNull Player player,
            @NotNull InteractionHand hand
    ) {
        ItemStack stack = player.getItemInHand(hand);

        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }

        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.pass(stack);
        }

        if (!depositAll(level, serverPlayer, stack)) {
            return InteractionResultHolder.pass(stack);
        }

        return InteractionResultHolder.consume(stack);
    }

    private static boolean depositAll(@NotNull Level level, @NotNull ServerPlayer player, @NotNull ItemStack stack) {
        IEconomyHook eco = SimpleEconomyAPI.ECONOMY;
        if (eco == null) {
            return false;
        }

        int coinCount = stack.getCount();
        if (coinCount <= 0) {
            return false;
        }

        if (!CoinDepositGuard.tryDeposit(player, coinCount)) {
            player.sendSystemMessage(
                net.minecraft.network.chat.Component.translatable(
                    "message.simpleeconomy.coin.deposit_rate_limited",
                    MoneyFormatter.formatWithCurrencyComponent(coinCount)
                )
            );
            return false;
        }

        eco.deposit(player, coinCount);
        stack.shrink(coinCount);

        player.sendSystemMessage(
                net.minecraft.network.chat.Component.translatable(
                        "message.simpleeconomy.coin.deposited",
                        MoneyFormatter.formatWithCurrencyComponent(coinCount)
                )
        );

        level.playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.PLAYERS,
                0.6f,
                1.2f
        );

        return true;
    }
}
