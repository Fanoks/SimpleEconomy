package pl.fanox.simpleeconomy.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.block.entity.MarketBlockEntity;
import pl.fanox.simpleeconomy.registry.ModMenus;

/** Menu for the Market block; opened for both owner and clients. */
public class MarketMenu extends AbstractContainerMenu {
    private static final int OFFER_SLOTS = 6;
    private static final int STORAGE_SLOTS = 27;

    private static final int DATA_SERVER_SHOP_FLAG = OFFER_SLOTS;

    private static final int GUI_WIDTH = 320;

    private static final int OFFER_START = 0;
    private static final int STORAGE_START = OFFER_START + OFFER_SLOTS;
    private static final int PLAYER_START = STORAGE_START + STORAGE_SLOTS;

    public static final int OWNER = 0;
    public static final int CLIENT = 1;

    private final int mode;
    private final MarketBlockEntity market;
    private final IItemHandler storage;
    private final IItemHandler offers;

    private final int[] syncedPrices = new int[OFFER_SLOTS];
    private boolean syncedServerShop;

    // Constructors
    public MarketMenu(int id, Inventory inv, MarketBlockEntity market, int mode) {
        super(ModMenus.MARKET.get(), id);
        this.mode = mode;
        this.market = market;

        this.storage = market.getStorage();
        this.offers = market.getOffers();

        addPriceDataSlots();

        addOfferSlots();
        addMarketStorageSlots();
        addPlayerInventory(inv);
    }

    private MarketMenu(
            int id,
            Inventory inv,
            MarketBlockEntity market,
            int mode,
            IItemHandler storage,
            IItemHandler offers
    ) {
        super(ModMenus.MARKET.get(), id);
        this.mode = mode;
        this.market = market;

        this.storage = storage;
        this.offers = offers;

        addPriceDataSlots();

        addOfferSlots();
        addMarketStorageSlots();
        addPlayerInventory(inv);
    }

    // Networking
    /**
     * Factory used by NeoForge for menu creation on the client.
     * Reads the block position and mode sent from the server.
     */
    public static MarketMenu fromNetwork(int id, @NotNull Inventory inv, @NotNull FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        int mode = buf.readInt();

        if (inv.player.level().getBlockEntity(pos) instanceof MarketBlockEntity marketBe) {
            return new MarketMenu(id, inv, marketBe, mode);
        }

        // Fallback: open a "safe" empty menu instead of crashing the client.
        // The associated screen will show a localized error and close.
        return new MarketMenu(
            id,
            inv,
            null,
            mode,
            new ItemStackHandler(STORAGE_SLOTS),
            new ItemStackHandler(OFFER_SLOTS)
        );
    }

    // Public API
    public boolean isOwner() {
        return mode == OWNER;
    }

    public MarketBlockEntity getMarket() {
        return market;
    }

    /** True when this Market is in Server Shop mode (owner = ZERO_UUID). */
    public boolean isServerShop() {
        if (market != null && market.getLevel() != null && market.getLevel().isClientSide) {
            return syncedServerShop;
        }

        if (market != null) {
            var owner = market.getOwner();
            return owner != null && owner.equals(MarketBlockEntity.ZERO_UUID);
        }

        return syncedServerShop;
    }

    public int getPrice(int offer) {
        if (offer < 0 || offer >= OFFER_SLOTS) return 0;
        return syncedPrices[offer];
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return market != null && market.isValid(player);
    }

    @Override
    @NotNull
    public ItemStack quickMoveStack(@NotNull Player player, int index) {
        if (index < 0 || index >= slots.size()) {
            return ItemStack.EMPTY;
        }

        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;

        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        // Non-owners: allow only inventory rearranging (main <-> hotbar). Never touch market slots.
        if (!isOwner()) {
            if (index < PLAYER_START) {
                return ItemStack.EMPTY;
            }

            int playerMainStart = PLAYER_START;
            int playerMainEnd = PLAYER_START + 27;
            int hotbarStart = playerMainEnd;
            int hotbarEnd = slots.size();

            boolean moved;
            if (index >= playerMainStart && index < playerMainEnd) {
                moved = moveItemStackTo(stack, hotbarStart, hotbarEnd, false);
            } else {
                moved = moveItemStackTo(stack, playerMainStart, playerMainEnd, false);
            }

            if (!moved) return ItemStack.EMPTY;
        }

        // Owner: normal behavior between player inventory and market storage.
        else {
            if (index >= PLAYER_START) {
                // player -> storage
                if (!moveItemStackTo(stack, STORAGE_START, PLAYER_START, false)) return ItemStack.EMPTY;
            } else {
                // market (offers/storage) -> player
                if (!moveItemStackTo(stack, PLAYER_START, slots.size(), true)) return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }

        return copy;
    }

    @Override
    public boolean clickMenuButton(@NotNull Player player, int id) {
        if (market == null) return false;

        int offer;
        int action;
        boolean legacy;

        // New UI prefix to avoid ambiguity with legacy ids for offer=0.
        if (id >= 1000) {
            int raw = id - 1000;
            offer = raw / 100;
            action = raw % 100;
            legacy = false;
        }

        // Legacy encoding (older UI): offer*10 + action
        else if (id >= 0 && id < 100) {
            offer = id / 10;
            action = id % 10;
            legacy = true;
        } else {
            // New encoding: offer*100 + action
            offer = id / 100;
            action = id % 100;
            legacy = false;
        }

        if (offer < 0 || offer >= OFFER_SLOTS) return false;

        if (isOwner()) {
            if (legacy) {
                switch (action) {
                    case 0 -> market.changePrice(offer, -1);
                    case 1 -> market.changePrice(offer, 1);
                    case 2 -> market.changePrice(offer, 10);
                }
            } else {
                switch (action) {
                    case 0 -> market.changePrice(offer, 1);
                    case 1 -> market.changePrice(offer, 10);
                    case 2 -> market.changePrice(offer, 100);
                    case 3 -> market.changePrice(offer, -1);
                    case 4 -> market.changePrice(offer, -10);
                    case 5 -> market.changePrice(offer, -100);
                }
            }
            broadcastChanges();
            return true;
        }

        // CLIENT: BUY
        if (action == 9) {
            market.tryBuy(player, offer);
            broadcastChanges();
            return true;
        }

        return false;
    }

    private void addPriceDataSlots() {
        addDataSlots(new ContainerData() {
            @Override
            public int get(int index) {
                if (index < 0 || index >= getCount()) return 0;

                if (index == DATA_SERVER_SHOP_FLAG) {
                    if (market != null) {
                        // Client: rely on synced value.
                        if (market.getLevel() != null && market.getLevel().isClientSide) {
                            return syncedServerShop ? 1 : 0;
                        }

                        // Server (or early init): read from the block entity.
                        var owner = market.getOwner();
                        return (owner != null && owner.equals(MarketBlockEntity.ZERO_UUID)) ? 1 : 0;
                    }
                    return syncedServerShop ? 1 : 0;
                }

                if (market != null) {
                    // Client: rely on synced values.
                    if (market.getLevel() != null && market.getLevel().isClientSide) {
                        return syncedPrices[index];
                    }

                    // Server (or early init): read source-of-truth directly from the block entity.
                    return market.getPrice(index);
                }

                return syncedPrices[index];
            }

            @Override
            public void set(int index, int value) {
                if (index < 0 || index >= getCount()) return;

                if (index == DATA_SERVER_SHOP_FLAG) {
                    syncedServerShop = value != 0;
                    return;
                }

                syncedPrices[index] = value;
            }

            @Override
            public int getCount() {
                return OFFER_SLOTS + 1;
            }
        });
    }

    // Slot layout
    private void addOfferSlots() {
        // Offers shown as actual slots, aligned with the right-side price/actions panel.
        int startX = 184;
        int startY = 18;

        for (int i = 0; i < OFFER_SLOTS; i++) {
            int x = startX;
            int y = startY + i * 18;

            addSlot(new SlotItemHandler(offers, i, x, y) {
                @Override
                public boolean mayPlace(@NotNull ItemStack stack) {
                    return isOwner();
                }

                @Override
                public boolean mayPickup(@NotNull Player player) {
                    return isOwner();
                }
            });
        }
    }

    private void addMarketStorageSlots() {
        int index = 0;
        // Storage (magazine) on the left, above the player inventory.
        int startX = 8;
        int startY = 18;

        // 3x9 = 27 slots
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                int x = startX + col * 18;
                int y = startY + row * 18;

                addSlot(new SlotItemHandler(storage, index++, x, y) {
                    @Override
                    public boolean mayPickup(@NotNull Player player) {
                        return isOwner();
                    }

                    @Override
                    public boolean mayPlace(@NotNull ItemStack stack) {
                        return isOwner();
                    }
                });
            }
        }
    }

    private void addPlayerInventory(Inventory inv) {
        int startX = 8;
        int startY = 84;

        // main inventory 3x9
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(
                        inv,
                        col + row * 9 + 9,
                        startX + col * 18,
                        startY + row * 18
                ));
            }
        }

        // hotbar
        int hotbarY = startY + 58;
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(
                    inv,
                    col,
                    startX + col * 18,
                    hotbarY
            ));
        }
    }
}
