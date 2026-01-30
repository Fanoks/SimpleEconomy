package pl.fanox.simpleeconomy.menu;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import pl.fanox.simpleeconomy.block.entity.PaymentButtonBlockEntity;
import pl.fanox.simpleeconomy.registry.ModMenus;

/** Minimal menu for configuring a Payment Button (no slots). */
public class PaymentButtonMenu extends AbstractContainerMenu {
    private final BlockPos pos;
    @Nullable
    private final PaymentButtonBlockEntity payButton;

    public PaymentButtonMenu(int id, @NotNull Inventory inv, @NotNull PaymentButtonBlockEntity payButton) {
        super(ModMenus.PAYMENT_BUTTON.get(), id);
        this.pos = payButton.getBlockPos();
        this.payButton = payButton;
    }

    private PaymentButtonMenu(int id, @NotNull Inventory inv, @NotNull BlockPos pos, @Nullable PaymentButtonBlockEntity payButton) {
        super(ModMenus.PAYMENT_BUTTON.get(), id);
        this.pos = pos;
        this.payButton = payButton;
    }

    /** Factory used by NeoForge for menu creation on the client. */
    public static PaymentButtonMenu fromNetwork(int id, @NotNull Inventory inv, @NotNull FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        if (inv.player.level().getBlockEntity(pos) instanceof PaymentButtonBlockEntity be) {
            return new PaymentButtonMenu(id, inv, pos, be);
        }
        return new PaymentButtonMenu(id, inv, pos, null);
    }

    @NotNull
    public BlockPos getPos() {
        return pos;
    }

    @Nullable
    public PaymentButtonBlockEntity getPayButton() {
        return payButton;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        if (payButton == null || payButton.isRemoved()) return false;
        return player.distanceToSqr(
                pos.getX() + 0.5,
                pos.getY() + 0.5,
                pos.getZ() + 0.5
        ) <= 64;
    }

    @Override
    @NotNull
    public ItemStack quickMoveStack(@NotNull Player player, int index) {
        return ItemStack.EMPTY;
    }
}
