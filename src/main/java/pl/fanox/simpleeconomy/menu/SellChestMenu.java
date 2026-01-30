package pl.fanox.simpleeconomy.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import pl.fanox.simpleeconomy.block.entity.SellChestBlockEntity;
import pl.fanox.simpleeconomy.registry.ModMenus;

public class SellChestMenu extends AbstractContainerMenu {
    public static final int STORAGE_SIZE = SellChestBlockEntity.STORAGE_SIZE;

    private final BlockPos pos;
    @Nullable
    private final SellChestBlockEntity chest;
    private final IItemHandler storage;

    public SellChestMenu(int id, @NotNull Inventory inv, @NotNull SellChestBlockEntity chest) {
        super(ModMenus.SELL_CHEST.get(), id);
        this.pos = chest.getBlockPos();
        this.chest = chest;
        this.storage = chest.getStorage();

        chest.startOpen(inv.player);

        addStorageSlots();
        addPlayerInventory(inv);
    }

    private SellChestMenu(int id, @NotNull Inventory inv, @NotNull BlockPos pos, @Nullable SellChestBlockEntity chest, @NotNull IItemHandler storage) {
        super(ModMenus.SELL_CHEST.get(), id);
        this.pos = pos;
        this.chest = chest;
        this.storage = storage;

        addStorageSlots();
        addPlayerInventory(inv);
    }

    public static SellChestMenu fromNetwork(int id, @NotNull Inventory inv, @NotNull FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        if (inv.player.level().getBlockEntity(pos) instanceof SellChestBlockEntity be) {
            return new SellChestMenu(id, inv, be);
        }

        // Safe fallback menu.
        return new SellChestMenu(id, inv, pos, null, new ItemStackHandler(STORAGE_SIZE));
    }

    @NotNull
    public BlockPos getPos() {
        return pos;
    }

    @Nullable
    public SellChestBlockEntity getChest() {
        return chest;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return chest != null && chest.isValid(player);
    }

    @Override
    public boolean clickMenuButton(@NotNull Player player, int id) {
        if (chest == null) return false;
        if (id == 0 && player instanceof net.minecraft.server.level.ServerPlayer sp) {
            chest.sellAll(sp);
            return true;
        }
        return false;
    }

    @Override
    public void removed(@NotNull Player player) {
        super.removed(player);
        if (chest == null) return;
        chest.stopOpen(player);
    }

    private void addStorageSlots() {
        // 3 rows x 9 columns
        int startX = 8;
        int startY = 18;
        int idx = 0;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new SlotItemHandler(storage, idx++, startX + col * 18, startY + row * 18));
            }
        }
    }

    private void addPlayerInventory(@NotNull Inventory inv) {
        int startX = 8;
        int startY = 84;

        // player main (3 rows)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inv, col + row * 9 + 9, startX + col * 18, startY + row * 18));
            }
        }

        // hotbar
        int hotbarY = startY + 58;
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inv, col, startX + col * 18, hotbarY));
        }
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        if (index < 0 || index >= slots.size()) {
            return ItemStack.EMPTY;
        }

        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;

        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        int storageEnd = STORAGE_SIZE;

        if (index < storageEnd) {
            // storage -> player
            if (!moveItemStackTo(stack, storageEnd, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            // player -> storage
            if (!moveItemStackTo(stack, 0, storageEnd, false)) return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }

        return copy;
    }
}
