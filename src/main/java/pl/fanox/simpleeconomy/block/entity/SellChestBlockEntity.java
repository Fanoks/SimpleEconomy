package pl.fanox.simpleeconomy.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.ChestLidController;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import pl.fanox.simpleeconomy.economy.EconomySavedData;
import pl.fanox.simpleeconomy.network.EconomySync;
import pl.fanox.simpleeconomy.registry.ModBlockEntities;
import pl.fanox.simpleeconomy.scoreboard.EconomyScoreboard;
import pl.fanox.simpleeconomy.scoreboard.MoneyFormatter;
import pl.fanox.simpleeconomy.sell.SellPriceManager;
import pl.fanox.simpleeconomy.menu.SellChestMenu;

public class SellChestBlockEntity extends BlockEntity implements MenuProvider {
    private static final String TAG_ITEMS = "Items";

    public static final int STORAGE_SIZE = 27;

    private final ItemStackHandler storage = new ItemStackHandler(STORAGE_SIZE) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private boolean droppedContents;

    private final ChestLidController lidController = new ChestLidController();

    private final ContainerOpenersCounter openersCounter = new ContainerOpenersCounter() {
        @Override
        protected void onOpen(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state) {
            level.playSound(null, pos, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.5F, level.getRandom().nextFloat() * 0.1F + 0.9F);
        }

        @Override
        protected void onClose(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state) {
            level.playSound(null, pos, SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, 0.5F, level.getRandom().nextFloat() * 0.1F + 0.9F);
        }

        @Override
        protected void openerCountChanged(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state, int oldCount, int openCount) {
            level.blockEvent(pos, state.getBlock(), 1, openCount);
        }

        @Override
        protected boolean isOwnContainer(@NotNull Player player) {
            if (!(player.containerMenu instanceof SellChestMenu menu)) return false;
            return menu.getChest() == SellChestBlockEntity.this;
        }
    };

    public SellChestBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SELL_CHEST.get(), pos, state);
    }

    public ItemStackHandler getStorage() {
        return storage;
    }

    public float getOpenNess(float partialTick) {
        return lidController.getOpenness(partialTick);
    }

    @Override
    public @NotNull Component getDisplayName() {
        return Component.translatable("block.simpleeconomy.sell_chest");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, @NotNull Inventory inv, @NotNull Player player) {
        return new SellChestMenu(id, inv, this);
    }

    public void startOpen(@NotNull Player player) {
        if (isRemoved()) return;
        Level level = getLevel();
        if (level == null || level.isClientSide) return;
        openersCounter.incrementOpeners(player, level, worldPosition, getBlockState());
    }

    public void stopOpen(@NotNull Player player) {
        if (isRemoved()) return;
        Level level = getLevel();
        if (level == null || level.isClientSide) return;
        openersCounter.decrementOpeners(player, level, worldPosition, getBlockState());
    }

    public static void serverTick(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull SellChestBlockEntity be) {
        be.openersCounter.recheckOpeners(level, pos, state);
    }

    public static void clientTick(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull SellChestBlockEntity be) {
        be.lidController.tickLid();
    }

    @Override
    public boolean triggerEvent(int id, int type) {
        if (id == 1) {
            lidController.shouldBeOpen(type > 0);
            return true;
        }
        return super.triggerEvent(id, type);
    }

    public boolean isValid(@NotNull Player player) {
        return !this.isRemoved() && player.distanceToSqr(
                worldPosition.getX() + 0.5,
                worldPosition.getY() + 0.5,
                worldPosition.getZ() + 0.5
        ) <= 64;
    }

    public long sellAll(@NotNull ServerPlayer player) {
        long total = 0L;

        SellPriceManager.ensureLoaded();

        for (int i = 0; i < storage.getSlots(); i++) {
            var stack = storage.getStackInSlot(i);
            if (stack.isEmpty()) continue;

            SellPriceManager.SellResult result = SellPriceManager.getSellResult(stack);
            if (result.totalPrice() <= 0L || result.consumedCount() <= 0) continue;

            total += result.totalPrice();
            if (result.consumedCount() >= stack.getCount()) {
                storage.setStackInSlot(i, net.minecraft.world.item.ItemStack.EMPTY);
            } else {
                var remaining = stack.copy();
                remaining.shrink(result.consumedCount());
                storage.setStackInSlot(i, remaining);
            }
        }

        if (total <= 0L) {
            player.displayClientMessage(Component.translatable("message.simpleeconomy.sellchest.nothing"), true);
            return 0L;
        }

        MinecraftServer server = player.getServer();
        EconomySavedData data = EconomySavedData.get(player.serverLevel());
        data.addBalance(server, player, total);

        EconomySync.sync(player, data.getBalance(player.getUUID()));
        EconomyScoreboard.update(server, player, data.getBalance(player.getUUID()));

        player.displayClientMessage(
                Component.translatable(
                        "message.simpleeconomy.sellchest.sold",
                        MoneyFormatter.formatWithCurrencyComponent(total)
                ),
                true
        );

        // Feedback for successful sell.
        Level lvl = getLevel();
        if (lvl != null) {
            float pitch = 0.9F + (lvl.getRandom().nextFloat() * 0.2F);
            lvl.playSound(null, worldPosition, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.8F, pitch);
        }

        setChanged();
        markUpdated();

        return total;
    }

    /** Drop all stored items into the world (server-side). Idempotent to prevent dupes. */
    public void dropContents(@NotNull Level level, @NotNull BlockPos pos) {
        if (level.isClientSide) return;
        if (droppedContents) return;
        droppedContents = true;

        for (int i = 0; i < storage.getSlots(); i++) {
            var stack = storage.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
            storage.setStackInSlot(i, net.minecraft.world.item.ItemStack.EMPTY);
        }

        setChanged();
    }

    private void markUpdated() {
        Level level = getLevel();
        if (level == null || level.isClientSide) return;
        var pos = getBlockPos();
        var state = level.getBlockState(pos);
        level.sendBlockUpdated(pos, state, state, 3);
        level.blockEntityChanged(pos);
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        tag.put(TAG_ITEMS, storage.serializeNBT(provider));
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        if (tag.contains(TAG_ITEMS)) {
            storage.deserializeNBT(provider, tag.getCompound(TAG_ITEMS));
        }

        // Allow contents to drop again after reload.
        droppedContents = false;
    }
}
