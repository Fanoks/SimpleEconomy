package pl.fanox.simpleeconomy.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import pl.fanox.simpleeconomy.economy.EconomySavedData;
import pl.fanox.simpleeconomy.network.EconomySync;
import pl.fanox.simpleeconomy.registry.ModBlockEntities;
import pl.fanox.simpleeconomy.scoreboard.EconomyScoreboard;
import pl.fanox.simpleeconomy.scoreboard.MoneyFormatter;
import pl.fanox.simpleeconomy.menu.PaymentButtonMenu;

import java.util.UUID;

public class PaymentButtonBlockEntity extends BlockEntity implements MenuProvider {
    public static final UUID ZERO_UUID = new UUID(0L, 0L);

    private static final String TAG_OWNER = "Owner";
    private static final String TAG_TARGET = "Target";
    private static final String TAG_AMOUNT = "Amount";
    private static final String TAG_TARGET_NAME = "TargetName";
    private static final String TAG_LABEL = "Label";

    private UUID owner;
    private UUID target;
    private String targetName;
    private String label;
    private long amount;

    public PaymentButtonBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PAYMENT_BUTTON.get(), pos, state);
    }

    // Menu

    @Override
    public @NotNull Component getDisplayName() {
        return Component.translatable("block.simpleeconomy.payment_button");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, @NotNull Inventory inv, @NotNull Player player) {
        return new PaymentButtonMenu(id, inv, this);
    }

    // Ownership/config

    public void setOwner(@NotNull ServerPlayer owner) {
        this.owner = owner.getUUID();
        setChanged();
    }

    /** Sets raw owner UUID. Use {@link #ZERO_UUID} to mark as server-owned. */
    public void setOwnerUuid(@NotNull UUID uuid) {
        this.owner = uuid;
        setChanged();
    }

    @Nullable
    public UUID getOwner() {
        return owner;
    }

    public boolean isServerOwned() {
        return owner != null && owner.equals(ZERO_UUID);
    }

    public boolean canConfigure(@NotNull ServerPlayer player) {
        if (player.hasPermissions(4)) return true;
        if (owner == null) return true;
        if (owner.equals(ZERO_UUID)) {
            // Server-owned buttons can only be configured by true ops.
            return false;
        }
        return owner.equals(player.getUUID());
    }

    public void setTargetPlayer(@NotNull ServerPlayer targetPlayer) {
        this.target = targetPlayer.getUUID();
        this.targetName = targetPlayer.getGameProfile().getName();
        setChanged();
    }

    /** Sets the payment target to the server account ({@link #ZERO_UUID}). */
    public void setTargetServer() {
        this.target = ZERO_UUID;
        this.targetName = null;
        setChanged();
    }

    public void configure(@NotNull ServerPlayer targetPlayer, long amount) {
        setTargetPlayer(targetPlayer);
        setAmount(amount);
    }

    public void configureServer(long amount) {
        setTargetServer();
        setAmount(amount);
    }

    public void setAmount(long amount) {
        this.amount = Math.max(0L, amount);
        setChanged();
    }

    public void setLabel(@Nullable String label) {
        if (label == null) {
            this.label = null;
        } else {
            String trimmed = label.trim();
            this.label = trimmed.isEmpty() ? null : trimmed;
        }
        setChanged();
    }

    @Nullable
    public String getLabel() {
        return label;
    }

    public boolean isConfigured() {
        return target != null && amount > 0L;
    }

    public boolean isTargetServer() {
        return target != null && target.equals(ZERO_UUID);
    }

    @NotNull
    public Component getTargetDisplayNameComponent() {
        if (isTargetServer()) {
            return Component.translatable("word.simpleeconomy.server");
        }
        return Component.literal(getTargetDisplayName());
    }

    @NotNull
    public String getTargetDisplayName() {
        if (isTargetServer()) return "Server";
        if (targetName != null && !targetName.isBlank()) return targetName;
        return target != null ? target.toString() : "";
    }

    @Nullable
    public UUID getTarget() {
        return target;
    }

    public long getAmount() {
        return amount;
    }

    // Payment action

    /**
     * Attempts to transfer configured amount from the clicking player to the configured target.
     * Returns true only if a transfer actually happened.
     */
    public boolean tryPay(@NotNull ServerPlayer payer) {
        if (level == null || level.isClientSide) return false;

        if (target == null || amount <= 0L) {
            payer.displayClientMessage(Component.translatable("message.simpleeconomy.paybutton.not_configured"), true);
            return false;
        }

        if (payer.getUUID().equals(target)) {
            payer.displayClientMessage(Component.translatable("message.simpleeconomy.paybutton.self"), true);
            return false;
        }

        EconomySavedData data = EconomySavedData.get(payer.serverLevel());
        long payerBalance = data.getBalance(payer.getUUID());
        if (payerBalance < amount) {
            payer.displayClientMessage(
                    Component.translatable(
                            "message.simpleeconomy.paybutton.not_enough",
                            MoneyFormatter.formatWithCurrencyComponent(amount)
                    ),
                    true
            );
            return false;
        }

        MinecraftServer server = payer.getServer();

        // Withdraw from payer
        data.addBalance(server, payer, -amount);
        EconomySync.sync(payer, data.getBalance(payer.getUUID()));

        // Server target: money is intentionally removed from the economy.
        if (isTargetServer()) {
            payer.sendSystemMessage(
                Component.translatable(
                    "message.simpleeconomy.paybutton.paid",
                    MoneyFormatter.formatWithCurrencyComponent(amount),
                    getTargetDisplayNameComponent()
                )
            );
            return true;
        }

        // Deposit to target (online -> scoreboard + sync, offline -> just saved data)
        ServerPlayer targetPlayer = server.getPlayerList().getPlayer(target);
        if (targetPlayer != null) {
            data.addBalance(server, targetPlayer, amount);
            EconomySync.sync(targetPlayer, data.getBalance(target));
            EconomyScoreboard.update(server, targetPlayer, data.getBalance(target));

            targetPlayer.sendSystemMessage(
                    Component.translatable(
                            "message.simpleeconomy.paybutton.received",
                            MoneyFormatter.formatWithCurrencyComponent(amount),
                            payer.getName()
                    )
            );
        } else {
            data.addBalance(target, amount);
        }

        payer.sendSystemMessage(
                Component.translatable(
                        "message.simpleeconomy.paybutton.paid",
                        MoneyFormatter.formatWithCurrencyComponent(amount),
                getTargetDisplayNameComponent()
                )
        );

        return true;
    }

    // Client sync

    @Override
    @NotNull
    public CompoundTag getUpdateTag(@NotNull HolderLookup.Provider provider) {
        // Send our custom fields to the client for rendering.
        return saveWithoutMetadata(provider);
    }

    @Override
    @Nullable
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // Persistence

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        if (owner != null) tag.putUUID(TAG_OWNER, owner);
        if (target != null) tag.putUUID(TAG_TARGET, target);
        if (targetName != null) tag.putString(TAG_TARGET_NAME, targetName);
        if (label != null) tag.putString(TAG_LABEL, label);
        tag.putLong(TAG_AMOUNT, amount);
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        if (tag.hasUUID(TAG_OWNER)) owner = tag.getUUID(TAG_OWNER);
        if (tag.hasUUID(TAG_TARGET)) target = tag.getUUID(TAG_TARGET);
        if (tag.contains(TAG_TARGET_NAME)) targetName = tag.getString(TAG_TARGET_NAME);
        if (tag.contains(TAG_LABEL)) label = tag.getString(TAG_LABEL);
        if (tag.contains(TAG_AMOUNT)) amount = tag.getLong(TAG_AMOUNT);
    }
}
