package pl.fanox.simpleeconomy.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.api.IEconomyHook;
import pl.fanox.simpleeconomy.api.SimpleEconomyAPI;
import pl.fanox.simpleeconomy.block.entity.MarketBlockEntity;
import pl.fanox.simpleeconomy.block.entity.PaymentButtonBlockEntity;
import pl.fanox.simpleeconomy.network.EconomySync;
import pl.fanox.simpleeconomy.network.QuestSync;
import pl.fanox.simpleeconomy.economy.EconomySavedData;
import pl.fanox.simpleeconomy.registry.ModItems;
import pl.fanox.simpleeconomy.quests.QuestManager;
import pl.fanox.simpleeconomy.quests.QuestConfigFileLoader;
import pl.fanox.simpleeconomy.scoreboard.MoneyFormatter;
import pl.fanox.simpleeconomy.sell.SellPriceManager;

public class EconomyCommands {
    private EconomyCommands() {}

        private static final long MAX_WITHDRAW_COINS = 500L;

        public static void register(@NotNull CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("eco")
                        // /eco balance [player]
                        .then(Commands.literal("balance")
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    showBalance(ctx.getSource(), player, player);
                                    return 1;
                                })
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(ctx -> {
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                            ServerPlayer viewer = ctx.getSource().getPlayerOrException();
                                            showBalance(ctx.getSource(), viewer, target);
                                            return 1;
                                        })
                                )
                        )

                        // /eco give <player> <amount>
                        .then(Commands.literal("give")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("amount", LongArgumentType.longArg(Long.MIN_VALUE))
                                                .executes(ctx -> {
                                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                                    long amount = LongArgumentType.getLong(ctx, "amount");

                                                    EconomySavedData data =
                                                            EconomySavedData.get(target.serverLevel());

                                                    MinecraftServer server = target.getServer();

                                                    data.addBalance(server, target, amount);
                                                    EconomySync.sync(target, data.getBalance(target.getUUID()));

                                                    ctx.getSource().sendSuccess(
                                                            () -> net.minecraft.network.chat.Component.translatable(
                                                                    "command.simpleeconomy.add",
                                                                    MoneyFormatter.formatWithCurrencyComponent(amount),
                                                                    target.getName().getString()
                                                            ),
                                                            true
                                                    );
                                                    return 1;
                                                })
                                        )
                                )

                                // /eco set <player> <amount>
                                .then(Commands.literal("set")
                                        .requires(src -> src.hasPermission(2))
                                        .then(Commands.argument("player", EntityArgument.player())
                                                .then(Commands.argument("amount", LongArgumentType.longArg(Long.MIN_VALUE))
                                                        .executes(ctx -> {
                                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                                            long amount = LongArgumentType.getLong(ctx, "amount");

                                                            EconomySavedData data =
                                                                    EconomySavedData.get(target.serverLevel());

                                                            MinecraftServer server = target.getServer();

                                                            data.setBalance(server, target, amount);
                                                            EconomySync.sync(target, amount);

                                                            ctx.getSource().sendSuccess(
                                                                    () -> net.minecraft.network.chat.Component.translatable(
                                                                            "command.simpleeconomy.set",
                                                                            target.getName().getString(),
                                                                            MoneyFormatter.formatWithCurrencyComponent(amount)
                                                                    ),
                                                                    true
                                                            );
                                                            return 1;
                                                        })
                                                )
                                        )
                                )
                        )


                        // /eco pay <player> <amount>
                        .then(Commands.literal("pay")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("amount", LongArgumentType.longArg(1))
                                                .executes(ctx -> {
                                                    ServerPlayer sender = ctx.getSource().getPlayerOrException();
                                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                                    long amount = LongArgumentType.getLong(ctx, "amount");

                                                    if (sender.getUUID().equals(target.getUUID())) {
                                                        ctx.getSource().sendFailure(
                                                                net.minecraft.network.chat.Component.translatable(
                                                                        "command.simpleeconomy.pay.self"
                                                                )
                                                        );
                                                        return 0;
                                                    }

                                                    EconomySavedData data = EconomySavedData.get(sender.serverLevel());

                                                    long senderBalance = data.getBalance(sender.getUUID());

                                                    if (senderBalance < amount) {
                                                        ctx.getSource().sendFailure(
                                                                net.minecraft.network.chat.Component.translatable(
                                                                        "command.simpleeconomy.pay.not_enough",
                                                                        MoneyFormatter.formatWithCurrencyComponent(amount)
                                                                )
                                                        );
                                                        return 0;
                                                    }

                                                    MinecraftServer server = sender.getServer();

                                                    // transfer
                                                    data.addBalance(server, sender, -amount);
                                                    data.addBalance(server, target, amount);

                                                    EconomySync.sync(sender, data.getBalance(sender.getUUID()));
                                                    EconomySync.sync(target, data.getBalance(target.getUUID()));

                                                    // messages
                                                    sender.sendSystemMessage(
                                                            net.minecraft.network.chat.Component.translatable(
                                                                    "command.simpleeconomy.pay.sent",
                                                                    MoneyFormatter.formatWithCurrencyComponent(amount),
                                                                    target.getName()
                                                            )
                                                    );

                                                    target.sendSystemMessage(
                                                            net.minecraft.network.chat.Component.translatable(
                                                                    "command.simpleeconomy.pay.received",
                                                                    MoneyFormatter.formatWithCurrencyComponent(amount),
                                                                    sender.getName()
                                                            )
                                                    );

                                                    return 1;
                                                })
                                        )
                                )
                        )

                        // /eco withdraw <amount>
                        .then(Commands.literal("withdraw")
                                .then(Commands.argument("amount", LongArgumentType.longArg(1))
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            long amount = LongArgumentType.getLong(ctx, "amount");

                                            if (amount > MAX_WITHDRAW_COINS) {
                                                ctx.getSource().sendFailure(
                                                        net.minecraft.network.chat.Component.translatable(
                                                                "command.simpleeconomy.withdraw.too_large",
                                                                MoneyFormatter.formatWithCurrencyComponent(MAX_WITHDRAW_COINS)
                                                        )
                                                );
                                                return 0;
                                            }

                                            IEconomyHook eco = SimpleEconomyAPI.ECONOMY;
                                            if (eco == null) {
                                                return 0;
                                            }

                                            if (!eco.withdraw(player, amount)) {
                                                ctx.getSource().sendFailure(
                                                        net.minecraft.network.chat.Component.translatable(
                                                                "command.simpleeconomy.pay.not_enough",
                                                                MoneyFormatter.formatWithCurrencyComponent(amount)
                                                        )
                                                );
                                                return 0;
                                            }

                                            giveCoins(player, amount);

                                            player.sendSystemMessage(
                                                    net.minecraft.network.chat.Component.translatable(
                                                            "command.simpleeconomy.withdraw.success",
                                                            MoneyFormatter.formatWithCurrencyComponent(amount)
                                                    )
                                            );

                                            return 1;
                                        })
                                )
                        )

                        // /eco quests
                        .then(Commands.literal("quests")
                                .then(Commands.literal("reload")
                                        .requires(src -> src.hasPermission(2))
                                        .executes(ctx -> {
                                            boolean used = QuestConfigFileLoader.reloadIfEnabled();
                                            if (!used) {
                                                ctx.getSource().sendFailure(
                                                        net.minecraft.network.chat.Component.translatable(
                                                                "command.simpleeconomy.quests.reload.disabled"
                                                        )
                                                );
                                                return 0;
                                            }

                                            ctx.getSource().sendSuccess(
                                                    () -> net.minecraft.network.chat.Component.translatable(
                                                            "command.simpleeconomy.quests.reload.success",
                                                            QuestConfigFileLoader.baseDir().toString()
                                                    ),
                                                    true
                                            );
                                            return 1;
                                        })
                                )
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();

                                    if (!QuestManager.questsEnabled()) {
                                        ctx.getSource().sendSuccess(
                                                () -> net.minecraft.network.chat.Component.translatable(
                                                        "command.simpleeconomy.quests.disabled"
                                                ),
                                                false
                                        );
                                        return 1;
                                    }

                                    QuestSync.openScreen(player);
                                    QuestSync.sendStatus(player);

                                    return 1;
                                })
                        )

                        // /eco sellprices ... (sell chest price file utilities)
                        .then(Commands.literal("sellprices")
                                .then(Commands.literal("reload")
                                        .requires(src -> src.hasPermission(2))
                                        .executes(ctx -> {
                                            SellPriceManager.reload();
                                            ctx.getSource().sendSuccess(
                                                    () -> net.minecraft.network.chat.Component.translatable(
                                                            "command.simpleeconomy.sellprices.reloaded",
                                                            SellPriceManager.getLoadedCount(),
                                                            SellPriceManager.filePath().toString()
                                                    ),
                                                    true
                                            );
                                            return 1;
                                        })
                                )
                                .then(Commands.literal("generate")
                                        .requires(src -> src.hasPermission(4))
                                        .executes(ctx -> generateSellPrices(ctx.getSource(), false))
                                        .then(Commands.argument("overwrite", BoolArgumentType.bool())
                                                .executes(ctx -> generateSellPrices(ctx.getSource(), BoolArgumentType.getBool(ctx, "overwrite")))
                                        )
                                )
                        )

                        // /eco market ... (admin utilities)
                        .then(Commands.literal("market")
                                .then(Commands.literal("info")
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            MarketBlockEntity market = getLookedAtMarket(player);
                                            if (market == null) {
                                                ctx.getSource().sendFailure(net.minecraft.network.chat.Component.translatable(
                                                        "command.simpleeconomy.market.not_looking"
                                                ));
                                                return 0;
                                            }

                                            if (market.getOwner() == null) {
                                                ctx.getSource().sendSuccess(
                                                        () -> net.minecraft.network.chat.Component.translatable(
                                                                "command.simpleeconomy.market.info.none"
                                                        ),
                                                        false
                                                );
                                                return 1;
                                            }

                                            if (MarketBlockEntity.ZERO_UUID.equals(market.getOwner())) {
                                                ctx.getSource().sendSuccess(
                                                        () -> net.minecraft.network.chat.Component.translatable(
                                                                "command.simpleeconomy.market.info.server"
                                                        ),
                                                        false
                                                );
                                                return 1;
                                            }

                                            MinecraftServer server = player.getServer();
                                            var ownerPlayer = server.getPlayerList().getPlayer(market.getOwner());

                                            if (ownerPlayer != null) {
                                                ctx.getSource().sendSuccess(
                                                        () -> net.minecraft.network.chat.Component.translatable(
                                                                "command.simpleeconomy.market.info.player",
                                                                ownerPlayer.getName()
                                                        ),
                                                        false
                                                );
                                            } else {
                                                ctx.getSource().sendSuccess(
                                                        () -> net.minecraft.network.chat.Component.translatable(
                                                                "command.simpleeconomy.market.info.uuid",
                                                                market.getOwner().toString()
                                                        ),
                                                        false
                                                );
                                            }

                                            return 1;
                                        })
                                )
                                .then(Commands.literal("server")
                                        .requires(src -> src.hasPermission(4))
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            MarketBlockEntity market = getLookedAtMarket(player);
                                            if (market == null) {
                                                ctx.getSource().sendFailure(net.minecraft.network.chat.Component.translatable(
                                                        "command.simpleeconomy.market.not_looking"
                                                ));
                                                return 0;
                                            }

                                            market.setOwnerUuid(MarketBlockEntity.ZERO_UUID);
                                            markMarketUpdated(market);

                                            ctx.getSource().sendSuccess(
                                                    () -> net.minecraft.network.chat.Component.translatable(
                                                            "command.simpleeconomy.market.owner_set_server"
                                                    ),
                                                    true
                                            );
                                            return 1;
                                        })
                                )
                                .then(Commands.literal("setowner")
                                        .requires(src -> src.hasPermission(4))
                                        .then(Commands.argument("player", EntityArgument.player())
                                                .executes(ctx -> {
                                                    ServerPlayer admin = ctx.getSource().getPlayerOrException();
                                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");

                                                    MarketBlockEntity market = getLookedAtMarket(admin);
                                                    if (market == null) {
                                                        ctx.getSource().sendFailure(net.minecraft.network.chat.Component.translatable(
                                                                "command.simpleeconomy.market.not_looking"
                                                        ));
                                                        return 0;
                                                    }

                                                    market.setOwner(target);
                                                    markMarketUpdated(market);

                                                    ctx.getSource().sendSuccess(
                                                            () -> net.minecraft.network.chat.Component.translatable(
                                                                    "command.simpleeconomy.market.owner_set_player",
                                                                    target.getName()
                                                            ),
                                                            true
                                                    );
                                                    return 1;
                                                })
                                        )
                                )
                        )

                        // /eco paybutton ... (payment button utilities)
                        .then(Commands.literal("paybutton")
                                .requires(src -> src.getEntity() instanceof ServerPlayer)
                                .then(Commands.literal("info")
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            PaymentButtonBlockEntity be = getLookedAtPayButton(player);
                                            if (be == null) {
                                                ctx.getSource().sendFailure(net.minecraft.network.chat.Component.translatable(
                                                        "command.simpleeconomy.paybutton.not_looking"
                                                ));
                                                return 0;
                                            }

                                            if (be.getTarget() == null || be.getAmount() <= 0L) {
                                                ctx.getSource().sendSuccess(
                                                        () -> net.minecraft.network.chat.Component.translatable(
                                                                "command.simpleeconomy.paybutton.info.not_configured"
                                                        ),
                                                        false
                                                );
                                                return 1;
                                            }

                                        if (PaymentButtonBlockEntity.ZERO_UUID.equals(be.getTarget())) {
                                            ctx.getSource().sendSuccess(
                                                    () -> net.minecraft.network.chat.Component.translatable(
                                                            "command.simpleeconomy.paybutton.info",
                                                            net.minecraft.network.chat.Component.translatable("word.simpleeconomy.server"),
                                                            MoneyFormatter.formatWithCurrencyComponent(be.getAmount())
                                                    ),
                                                    false
                                            );
                                            return 1;
                                        }

                                            MinecraftServer server = player.getServer();
                                            var targetPlayer = server.getPlayerList().getPlayer(be.getTarget());

                                            if (targetPlayer != null) {
                                                ctx.getSource().sendSuccess(
                                                        () -> net.minecraft.network.chat.Component.translatable(
                                                                "command.simpleeconomy.paybutton.info",
                                                                targetPlayer.getName(),
                                                                MoneyFormatter.formatWithCurrencyComponent(be.getAmount())
                                                        ),
                                                        false
                                                );
                                            } else {
                                                ctx.getSource().sendSuccess(
                                                        () -> net.minecraft.network.chat.Component.translatable(
                                                                "command.simpleeconomy.paybutton.info.uuid",
                                                                be.getTarget().toString(),
                                                                MoneyFormatter.formatWithCurrencyComponent(be.getAmount())
                                                        ),
                                                        false
                                                );
                                            }

                                            return 1;
                                        })
                                )
                                .then(Commands.literal("set")
                                        .then(Commands.literal("server")
                                                .then(Commands.argument("amount", LongArgumentType.longArg(1))
                                                        .executes(ctx -> {
                                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                                            long amount = LongArgumentType.getLong(ctx, "amount");

                                                            PaymentButtonBlockEntity be = getLookedAtPayButton(player);
                                                            if (be == null) {
                                                                ctx.getSource().sendFailure(net.minecraft.network.chat.Component.translatable(
                                                                        "command.simpleeconomy.paybutton.not_looking"
                                                                ));
                                                                return 0;
                                                            }

                                                            if (!be.canConfigure(player)) {
                                                                ctx.getSource().sendFailure(net.minecraft.network.chat.Component.translatable(
                                                                        "command.simpleeconomy.paybutton.not_owner"
                                                                ));
                                                                return 0;
                                                            }

                                                            be.configureServer(amount);
                                                            markBlockEntityUpdated(be);

                                                            ctx.getSource().sendSuccess(
                                                                    () -> net.minecraft.network.chat.Component.translatable(
                                                                            "command.simpleeconomy.paybutton.set",
                                                                            net.minecraft.network.chat.Component.translatable("word.simpleeconomy.server"),
                                                                            MoneyFormatter.formatWithCurrencyComponent(amount)
                                                                    ),
                                                                    true
                                                            );
                                                            return 1;
                                                        })
                                                )
                                        )
                                        .then(Commands.argument("player", EntityArgument.player())
                                                .then(Commands.argument("amount", LongArgumentType.longArg(1))
                                                        .executes(ctx -> {
                                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                                            long amount = LongArgumentType.getLong(ctx, "amount");

                                                            PaymentButtonBlockEntity be = getLookedAtPayButton(player);
                                                            if (be == null) {
                                                                ctx.getSource().sendFailure(net.minecraft.network.chat.Component.translatable(
                                                                        "command.simpleeconomy.paybutton.not_looking"
                                                                ));
                                                                return 0;
                                                            }

                                                            if (!be.canConfigure(player)) {
                                                                ctx.getSource().sendFailure(net.minecraft.network.chat.Component.translatable(
                                                                        "command.simpleeconomy.paybutton.not_owner"
                                                                ));
                                                                return 0;
                                                            }

                                                            be.configure(target, amount);
                                                            markBlockEntityUpdated(be);

                                                            ctx.getSource().sendSuccess(
                                                                    () -> net.minecraft.network.chat.Component.translatable(
                                                                            "command.simpleeconomy.paybutton.set",
                                                                            target.getName(),
                                                                            MoneyFormatter.formatWithCurrencyComponent(amount)
                                                                    ),
                                                                    true
                                                            );
                                                            return 1;
                                                        })
                                                )
                                        )
                                )

                                .then(Commands.literal("label")
                                        .then(Commands.argument("text", StringArgumentType.greedyString())
                                                .executes(ctx -> {
                                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                                    String text = StringArgumentType.getString(ctx, "text");

                                                    PaymentButtonBlockEntity be = getLookedAtPayButton(player);
                                                    if (be == null) {
                                                        ctx.getSource().sendFailure(net.minecraft.network.chat.Component.translatable(
                                                                "command.simpleeconomy.paybutton.not_looking"
                                                        ));
                                                        return 0;
                                                    }

                                                    if (!be.canConfigure(player)) {
                                                        ctx.getSource().sendFailure(net.minecraft.network.chat.Component.translatable(
                                                                "command.simpleeconomy.paybutton.not_owner"
                                                        ));
                                                        return 0;
                                                    }

                                                    be.setLabel(text);
                                                    markBlockEntityUpdated(be);

                                                    ctx.getSource().sendSuccess(
                                                            () -> net.minecraft.network.chat.Component.translatable(
                                                                    "command.simpleeconomy.paybutton.label",
                                                                    text
                                                            ),
                                                            true
                                                    );
                                                    return 1;
                                                })
                                        )
                                )

                                .then(Commands.literal("owner")
                                        .then(Commands.literal("info")
                                                .executes(ctx -> {
                                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                                    PaymentButtonBlockEntity be = getLookedAtPayButton(player);
                                                    if (be == null) {
                                                        ctx.getSource().sendFailure(net.minecraft.network.chat.Component.translatable(
                                                                "command.simpleeconomy.paybutton.not_looking"
                                                        ));
                                                        return 0;
                                                    }

                                                    if (be.getOwner() == null) {
                                                        ctx.getSource().sendSuccess(
                                                                () -> net.minecraft.network.chat.Component.translatable(
                                                                        "command.simpleeconomy.paybutton.owner.info.none"
                                                                ),
                                                                false
                                                        );
                                                        return 1;
                                                    }

                                                    if (PaymentButtonBlockEntity.ZERO_UUID.equals(be.getOwner())) {
                                                        ctx.getSource().sendSuccess(
                                                                () -> net.minecraft.network.chat.Component.translatable(
                                                                        "command.simpleeconomy.paybutton.owner.info.server"
                                                                ),
                                                                false
                                                        );
                                                        return 1;
                                                    }

                                                    MinecraftServer server = player.getServer();
                                                    var ownerPlayer = server.getPlayerList().getPlayer(be.getOwner());

                                                    if (ownerPlayer != null) {
                                                        ctx.getSource().sendSuccess(
                                                                () -> net.minecraft.network.chat.Component.translatable(
                                                                        "command.simpleeconomy.paybutton.owner.info.player",
                                                                        ownerPlayer.getName()
                                                                ),
                                                                false
                                                        );
                                                    } else {
                                                        ctx.getSource().sendSuccess(
                                                                () -> net.minecraft.network.chat.Component.translatable(
                                                                        "command.simpleeconomy.paybutton.owner.info.uuid",
                                                                        be.getOwner().toString()
                                                                ),
                                                                false
                                                        );
                                                    }

                                                    return 1;
                                                })
                                        )
                                        .then(Commands.literal("server")
                                                .requires(src -> src.hasPermission(4))
                                                .executes(ctx -> {
                                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                                    PaymentButtonBlockEntity be = getLookedAtPayButton(player);
                                                    if (be == null) {
                                                        ctx.getSource().sendFailure(net.minecraft.network.chat.Component.translatable(
                                                                "command.simpleeconomy.paybutton.not_looking"
                                                        ));
                                                        return 0;
                                                    }

                                                    be.setOwnerUuid(PaymentButtonBlockEntity.ZERO_UUID);
                                                    markBlockEntityUpdated(be);

                                                    ctx.getSource().sendSuccess(
                                                            () -> net.minecraft.network.chat.Component.translatable(
                                                                    "command.simpleeconomy.paybutton.owner_set_server"
                                                            ),
                                                            true
                                                    );
                                                    return 1;
                                                })
                                        )
                                        .then(Commands.literal("setowner")
                                                .requires(src -> src.hasPermission(4))
                                                .then(Commands.argument("player", EntityArgument.player())
                                                        .executes(ctx -> {
                                                            ServerPlayer admin = ctx.getSource().getPlayerOrException();
                                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");

                                                            PaymentButtonBlockEntity be = getLookedAtPayButton(admin);
                                                            if (be == null) {
                                                                ctx.getSource().sendFailure(net.minecraft.network.chat.Component.translatable(
                                                                        "command.simpleeconomy.paybutton.not_looking"
                                                                ));
                                                                return 0;
                                                            }

                                                            be.setOwner(target);
                                                            markBlockEntityUpdated(be);

                                                            ctx.getSource().sendSuccess(
                                                                    () -> net.minecraft.network.chat.Component.translatable(
                                                                            "command.simpleeconomy.paybutton.owner_set_player",
                                                                            target.getName()
                                                                    ),
                                                                    true
                                                            );
                                                            return 1;
                                                        })
                                                )
                                        )
                                )
                        )
        );
    }

        private static int generateSellPrices(@NotNull CommandSourceStack source, boolean overwrite) {
                int wrote = SellPriceManager.generate(overwrite);
                if (wrote == -1) {
                        source.sendFailure(net.minecraft.network.chat.Component.translatable(
                                        "command.simpleeconomy.sellprices.exists",
                                        SellPriceManager.filePath().toString()
                        ));
                        return 0;
                }

                source.sendSuccess(
                                () -> net.minecraft.network.chat.Component.translatable(
                                                "command.simpleeconomy.sellprices.generated",
                                                wrote,
                                                SellPriceManager.filePath().toString()
                                ),
                                true
                );
                return 1;
        }

    private static void markBlockEntityUpdated(@NotNull BlockEntity be) {
        Level level = be.getLevel();
        if (level == null || level.isClientSide) return;
        var pos = be.getBlockPos();
        var state = level.getBlockState(pos);
        level.sendBlockUpdated(pos, state, state, 3);
        level.blockEntityChanged(pos);
    }

    private static void markMarketUpdated(@NotNull MarketBlockEntity market) {
        Level level = market.getLevel();
        if (level == null || level.isClientSide) return;
        var pos = market.getBlockPos();
        var state = level.getBlockState(pos);
        level.sendBlockUpdated(pos, state, state, 3);
        level.blockEntityChanged(pos);
    }

    private static MarketBlockEntity getLookedAtMarket(@NotNull ServerPlayer player) {
        Level level = player.level();
        Vec3 start = player.getEyePosition(1.0F);
        Vec3 end = start.add(player.getLookAngle().scale(6.0D));

        BlockHitResult hit = level.clip(new ClipContext(
                start,
                end,
                ClipContext.Block.OUTLINE,
                ClipContext.Fluid.NONE,
                player
        ));

        if (hit.getType() != HitResult.Type.BLOCK) {
            return null;
        }

        BlockEntity be = level.getBlockEntity(hit.getBlockPos());
        return be instanceof MarketBlockEntity market ? market : null;
    }

        private static PaymentButtonBlockEntity getLookedAtPayButton(@NotNull ServerPlayer player) {
                Level level = player.level();
                Vec3 start = player.getEyePosition(1.0F);
                Vec3 end = start.add(player.getLookAngle().scale(6.0D));

                BlockHitResult hit = level.clip(new ClipContext(
                                start,
                                end,
                                ClipContext.Block.OUTLINE,
                                ClipContext.Fluid.NONE,
                                player
                ));

                if (hit.getType() != HitResult.Type.BLOCK) {
                        return null;
                }

                BlockEntity be = level.getBlockEntity(hit.getBlockPos());
                return be instanceof PaymentButtonBlockEntity pay ? pay : null;
        }

        private static void giveCoins(@NotNull ServerPlayer player, long amount) {
                long remaining = amount;
                int maxStackSize = ModItems.COIN.get().getDefaultMaxStackSize();
                while (remaining > 0) {
                        int count = (int) Math.min((long) maxStackSize, remaining);
                        ItemStack stack = new ItemStack(ModItems.COIN.get(), count);
                        if (!player.getInventory().add(stack)) {
                                player.drop(stack, false);
                        }
                        remaining -= count;
                }

                EconomySavedData data = EconomySavedData.get(player.serverLevel());
                EconomySync.sync(player, data.getBalance(player.getUUID()));
        }

        private static void showBalance(
                        @NotNull CommandSourceStack source,
                        @NotNull ServerPlayer viewer,
                        @NotNull ServerPlayer target
        ) {
        EconomySavedData data = EconomySavedData.get(target.serverLevel());
        long balance = data.getBalance(target.getUUID());

        source.sendSuccess(
                () -> net.minecraft.network.chat.Component.translatable(
                        "command.simpleeconomy.balance",
                        target.getName().getString(),
                        MoneyFormatter.formatWithCurrencyComponent(balance)
                ),
                true
        );
    }
}
