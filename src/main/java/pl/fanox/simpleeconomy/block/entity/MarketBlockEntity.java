package pl.fanox.simpleeconomy.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import pl.fanox.simpleeconomy.economy.EconomySavedData;
import pl.fanox.simpleeconomy.api.IEconomyHook;
import pl.fanox.simpleeconomy.api.SimpleEconomyAPI;
import pl.fanox.simpleeconomy.network.EconomySync;
import pl.fanox.simpleeconomy.registry.ModBlockEntities;
import pl.fanox.simpleeconomy.registry.ModBlocks;
import pl.fanox.simpleeconomy.scoreboard.EconomyScoreboard;
import pl.fanox.simpleeconomy.menu.MarketMenu;

import java.util.UUID;

public class MarketBlockEntity extends BlockEntity implements MenuProvider {
    public static final UUID ZERO_UUID = new UUID(0L, 0L);
    private UUID owner;

    // Anti-dupe: ensure we never drop contents twice.
    private boolean droppedContents;

    public static final int STORAGE_SIZE = 27; // 3x9
    public static final int OFFER_SIZE = 6;

    private final int[] prices = new int[OFFER_SIZE];

    private final ItemStackHandler storage = new ItemStackHandler(STORAGE_SIZE) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private final ItemStackHandler offers = new ItemStackHandler(OFFER_SIZE) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    public MarketBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MARKET.get(), pos, state);
    }

    @Override
    @NotNull
    public Component getDisplayName() {
        return Component.translatable("block.simpleeconomy.market");
    }

    // Menu

    @Override
    @Nullable
    public AbstractContainerMenu createMenu(
            int id,
            @NotNull Inventory inv,
            @NotNull Player player
    ) {
        int mode = getMenuModeFor(player);
        return new MarketMenu(id, inv, this, mode);
    }

    /**
     * Determines which UI mode should open for a given player.
     *
     * <p>Important: this must match what {@link pl.fanox.simpleeconomy.block.MarketBlock} sends to the client,
     * otherwise the client and server will disagree about which buttons are available.
     */
    public int getMenuModeFor(@NotNull Player player) {
        if (owner == null) return MarketMenu.CLIENT;

        // Server shop: ops can edit prices, but default open should allow them to BUY.
        // Hold sneak (shift) while opening to get OWNER controls.
        if (owner.equals(ZERO_UUID)) {
            return (player.hasPermissions(4) && player.isShiftKeyDown()) ? MarketMenu.OWNER : MarketMenu.CLIENT;
        }

        return owner.equals(player.getUUID()) ? MarketMenu.OWNER : MarketMenu.CLIENT;
    }

    public boolean isValid(@NotNull Player player) {
        return !this.isRemoved() && player.distanceToSqr(
                worldPosition.getX() + 0.5,
                worldPosition.getY() + 0.5,
                worldPosition.getZ() + 0.5
        ) <= 64;
    }

    // Ownership

    public void setOwner(ServerPlayer owner) {
        this.owner = owner.getUUID();
        setChanged();
    }

    /**
     * Sets the raw owner UUID. Use {@link #ZERO_UUID} to mark this market as a server shop (no owner).
     */
    public void setOwnerUuid(@NotNull UUID uuid) {
        this.owner = uuid;
        setChanged();
    }

    // Test helper: allows simulating redstone-cleared ownership.
    public void setOwnerPower(UUID uuid) {
        this.owner = uuid;
        setChanged();
    }

    public UUID getOwner() {
        return owner;
    }

    public boolean isOwner(Player player) {
        if (owner == null) return false;
        if (owner.equals(ZERO_UUID)) {
            return player.hasPermissions(4);
        }
        return owner.equals(player.getUUID());
    }

    /**
     * Drops a single Market item that preserves all block entity data (storage/offers/prices/owner).
     * Anti-dupe: idempotent and clears internal handlers.
     */
    public void dropAsItemWithContents(@NotNull net.minecraft.world.level.Level level, @NotNull BlockPos pos) {
        if (level.isClientSide) return;
        if (droppedContents) return;
        droppedContents = true;

        ItemStack stack = new ItemStack(ModBlocks.MARKET.get());

        // Save this block entity data into the dropped item.
        CompoundTag beTag = this.saveWithoutMetadata(level.registryAccess());
        BlockItem.setBlockEntityData(stack, ModBlockEntities.MARKET.get(), beTag);

        Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);

        // Clear handlers to avoid any chance of double-drops from other hooks.
        clearAllItems();
        setChanged();
    }

    private void clearAllItems() {
        for (int i = 0; i < storage.getSlots(); i++) {
            if (!storage.getStackInSlot(i).isEmpty()) {
                storage.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
        for (int i = 0; i < offers.getSlots(); i++) {
            if (!offers.getStackInSlot(i).isEmpty()) {
                offers.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }

        tag.put("Storage", storage.serializeNBT(provider));
        tag.put("Offers", offers.serializeNBT(provider));
        tag.putIntArray("Prices", prices);
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        if (tag.hasUUID("Owner")) {
            owner = tag.getUUID("Owner");
        }

        if (tag.contains("Storage")) {
            storage.deserializeNBT(provider, tag.getCompound("Storage"));
        }

        if (tag.contains("Offers")) {
            offers.deserializeNBT(provider, tag.getCompound("Offers"));
        }

        if (tag.contains("Prices")) {
            int[] arr = tag.getIntArray("Prices");
            System.arraycopy(arr, 0, prices, 0, Math.min(arr.length, prices.length));
        }
    }

    public ItemStackHandler getStorage() {
        return storage;
    }

    public ItemStackHandler getOffers() {
        return offers;
    }

    public int getPrice(int offer) {
        if (offer < 0 || offer >= OFFER_SIZE) return 0;
        return prices[offer];
    }

    public void changePrice(int offer, int delta) {
        if (offer < 0 || offer >= OFFER_SIZE) return;
        prices[offer] = Math.max(0, prices[offer] + delta);
        setChanged();
    }

    public void tryBuy(@NotNull Player player, int offerID) {
        if (level == null || level.isClientSide) return;
        if (!(player instanceof ServerPlayer buyer)) return;
        if (offerID < 0 || offerID >= OFFER_SIZE) return;

        UUID ownerUuid = this.owner;
        boolean isServerShop = ownerUuid != null && ownerUuid.equals(ZERO_UUID);
        boolean hasOwner = ownerUuid != null && !ownerUuid.equals(ZERO_UUID);

        IEconomyHook eco = SimpleEconomyAPI.ECONOMY;
        if (eco == null) return;

        ItemStack offerTemplate = offers.getStackInSlot(offerID);
        if (offerTemplate.isEmpty()) return;

        long price = prices[offerID];
        if (price <= 0) return;

        // Ensure the buyer has enough money.
        if (!eco.has(buyer, price)) return;

        int needed = offerTemplate.getCount();
        if (needed <= 0) return;

        // Player-owned shop: ensure we have enough items in storage.
        // Server shop (owner=ZERO_UUID): infinite stock, do not check storage.
        if (!isServerShop) {
            if (!hasInStorage(offerTemplate, needed)) return;
        }

        // Transaction
        if (!eco.withdraw(buyer, price)) return;

        // Player-owned shop: consume items from storage. Server shop: never consumes stock.
        if (!isServerShop) {
            if (!removeFromStorage(offerTemplate, needed)) {
                eco.deposit(buyer, price);
                return;
            }
        }

        EconomySavedData data = EconomySavedData.get(buyer.serverLevel());

        if (hasOwner) {
            data.addBalance(ownerUuid, price);

            ServerPlayer ownerPlayer = buyer.server.getPlayerList().getPlayer(ownerUuid);
            if (ownerPlayer != null) {
                EconomySync.sync(ownerPlayer, data.getBalance(ownerUuid));
                EconomyScoreboard.update(buyer.server, ownerPlayer, data.getBalance(ownerUuid));
            }
        }

        ItemStack sold = offerTemplate.copy();
        giveToPlayer(buyer, sold);

        setChanged();
    }

    private boolean hasInStorage(ItemStack template, int count) {
        int found = 0;

        for (int i = 0; i < storage.getSlots(); i++) {
            ItemStack s = storage.getStackInSlot(i);
            if (ItemStack.isSameItemSameComponents(s, template)) {
                found += s.getCount();
                if (found >= count) return true;
            }
        }
        return false;
    }

    private boolean removeFromStorage(ItemStack template, int count) {
        int remaining = count;

        for (int i = 0; i < storage.getSlots(); i++) {
            ItemStack s = storage.getStackInSlot(i);
            if (!ItemStack.isSameItemSameComponents(s, template)) continue;

            int toExtract = Math.min(remaining, s.getCount());
            if (toExtract <= 0) continue;

            int extracted = storage.extractItem(i, toExtract, false).getCount();
            remaining -= extracted;
            if (remaining <= 0) return true;
        }

        return false;
    }

    private void giveToPlayer(@NotNull Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }
}
