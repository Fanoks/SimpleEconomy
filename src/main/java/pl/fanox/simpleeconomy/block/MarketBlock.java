package pl.fanox.simpleeconomy.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.item.AxeItem;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import pl.fanox.simpleeconomy.block.entity.MarketBlockEntity;
import pl.fanox.simpleeconomy.menu.MarketMenu;

public class MarketBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final MapCodec<MarketBlock> CODEC = simpleCodec(MarketBlock::new);

    public MarketBlock(Properties props) {
        super(props);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    @NotNull
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    @NotNull
    public RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public boolean useShapeForLightOcclusion(@NotNull BlockState state) {
        return true;
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new MarketBlockEntity(pos, state);
    }

    @Override
    @NotNull
    protected InteractionResult useWithoutItem(
            @NotNull BlockState state,
            Level level,
            @NotNull BlockPos pos,
            @NotNull Player player,
            @NotNull BlockHitResult hit
    ) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof MarketBlockEntity market) {
                serverPlayer.openMenu(
                        market,
                        buf -> {
                            buf.writeBlockPos(pos);
                            buf.writeInt(market.getMenuModeFor(serverPlayer));
                        }
                );
            }
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void setPlacedBy(
            Level level,
            @NotNull BlockPos pos,
            @NotNull BlockState state,
            LivingEntity placer,
            @NotNull ItemStack stack
    ) {
        if (level.isClientSide) return;
        if (!(placer instanceof ServerPlayer player)) return;

        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof MarketBlockEntity market) {
            // If the item carried block-entity data (picked up market), keep its saved owner.
            // Otherwise set owner to the placer.
            // NOTE: ZERO_UUID is treated as a server shop (no owner) and must be preserved.
            if (market.getOwner() == null) {
                boolean hasBeData = stack.has(DataComponents.BLOCK_ENTITY_DATA);
                if (!hasBeData) {
                    // Vanilla/creative-placed fresh block: claim it.
                    market.setOwner(player);
                } else {
                    // Data-carrying block with missing owner (tampered/buggy item): do NOT allow takeover.
                    market.setOwnerUuid(MarketBlockEntity.ZERO_UUID);
                }
            }
        }
    }

    @Override
    public boolean canEntityDestroy(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull Entity entity) {
        // Prevent grief via Wither/Dragon/etc. Players are handled by break logic.
        return false;
    }

    private static boolean canBreak(@NotNull Level level, @NotNull BlockPos pos, @NotNull Player player) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof MarketBlockEntity market)) return false;

        // Server shop: indestructible except by true ops.
        if (MarketBlockEntity.ZERO_UUID.equals(market.getOwner())) {
            return player.hasPermissions(4);
        }

        // Normal market
        if (player.isCreative()) return true;
        if (player.hasPermissions(4)) return true;
        return market.isOwner(player);
    }

    @Override
    public float getDestroyProgress(@NotNull BlockState state, @NotNull Player player, @NotNull BlockGetter level, @NotNull BlockPos pos) {
        // Prevent mining progress for unauthorized players (client + server).
        // This avoids "progress resets" flicker when the server rejects the break.
        if (level instanceof Level lvl) {
            if (!canBreak(lvl, pos, player)) return 0.0F;
        }

        // Fallback: if tags aren't being applied for some reason, still let axes break this faster.
        // (Vanilla uses mineable tags for tool effectiveness, but we want predictable gameplay.)
        float progress = super.getDestroyProgress(state, player, level, pos);
        if (player.getMainHandItem().getItem() instanceof AxeItem) {
            return progress * 5.0F;
        }
        return progress;
    }

    @Override
    public boolean onDestroyedByPlayer(
            @NotNull BlockState state,
            @NotNull Level level,
            @NotNull BlockPos pos,
            @NotNull Player player,
            boolean willHarvest,
            @NotNull FluidState fluid
    ) {
        if (!level.isClientSide) {
            BlockEntity be = level.getBlockEntity(pos);

            if (!canBreak(level, pos, player)) {
                // Hard deny: do not remove the block.
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.simpleeconomy.market.break_denied"), true);
                return false;
            }

            // Authorized survival break: drop as a block item with saved contents.
            if (!player.isCreative() && be instanceof MarketBlockEntity market) {
                market.dropAsItemWithContents(level, pos);
            }
        }

        return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
    }

    @Override
    @NotNull
    public PushReaction getPistonPushReaction(@NotNull BlockState state) {
        // Prevent piston-based movement/breaking exploits.
        return PushReaction.BLOCK;
    }

    @Override
    @Nullable
    public MenuProvider getMenuProvider(@NotNull BlockState state, Level level, @NotNull BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        return be instanceof MarketBlockEntity market ? market : null;
    }

}
