package pl.fanox.simpleeconomy.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import pl.fanox.simpleeconomy.block.entity.PaymentButtonBlockEntity;

/**
 * A simple "payment button" block: pulses redstone and transfers money when clicked.
 * Configuration (target player + amount) is stored in the block entity and is typically set via commands.
 */
public class PaymentButtonBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty POWERED = BooleanProperty.create("powered");

    public static final int PRESS_DURATION_TICKS = 20;

        // Keep collision low so players can walk past; keep outline larger so the sign can be clicked.
        private static final VoxelShape COLLISION_SHAPE = Block.box(0, 0, 0, 16, 2, 16);
        private static final VoxelShape OUTLINE_SOUTH = net.minecraft.world.phys.shapes.Shapes.or(
            COLLISION_SHAPE,
            Block.box(2, 4, 14, 14, 12, 15),
            Block.box(6, 7, 15, 10, 9, 16),
            Block.box(7, 2, 14.25, 9, 4, 14.75)
        );
        private static final VoxelShape OUTLINE_NORTH = net.minecraft.world.phys.shapes.Shapes.or(
            COLLISION_SHAPE,
            Block.box(2, 4, 1, 14, 12, 2),
            Block.box(6, 7, 0, 10, 9, 1),
            Block.box(7, 2, 1.25, 9, 4, 1.75)
        );
        private static final VoxelShape OUTLINE_EAST = net.minecraft.world.phys.shapes.Shapes.or(
            COLLISION_SHAPE,
            Block.box(14, 4, 2, 15, 12, 14),
            Block.box(15, 7, 6, 16, 9, 10),
            Block.box(14.25, 2, 7, 14.75, 4, 9)
        );
        private static final VoxelShape OUTLINE_WEST = net.minecraft.world.phys.shapes.Shapes.or(
            COLLISION_SHAPE,
            Block.box(1, 4, 2, 2, 12, 14),
            Block.box(0, 7, 6, 1, 9, 10),
            Block.box(1.25, 2, 7, 1.75, 4, 9)
        );

    public static final MapCodec<PaymentButtonBlock> CODEC = simpleCodec(PaymentButtonBlock::new);

    public PaymentButtonBlock(Properties props) {
        super(props);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(POWERED, false));
    }

    @Override
    @NotNull
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(POWERED, false);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED);
    }

    @Override
    @NotNull
    public RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    @NotNull
    public VoxelShape getCollisionShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return COLLISION_SHAPE;
    }

    @Override
    @NotNull
    public VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case NORTH -> OUTLINE_NORTH;
            case EAST -> OUTLINE_EAST;
            case WEST -> OUTLINE_WEST;
            default -> OUTLINE_SOUTH;
        };
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new PaymentButtonBlockEntity(pos, state);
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
        // Client: let the server decide. We return sidedSuccess so arm swing works.
        if (level.isClientSide) {
            return InteractionResult.sidedSuccess(true);
        }

        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.CONSUME;
        }

        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof PaymentButtonBlockEntity payBe)) {
            return InteractionResult.CONSUME;
        }

        // Sneak-right-click: open config GUI.
        if (serverPlayer.isCrouching()) {
            serverPlayer.openMenu(payBe, buf -> buf.writeBlockPos(pos));
            return InteractionResult.CONSUME;
        }

        if (state.getValue(POWERED)) {
            return InteractionResult.CONSUME;
        }

        boolean success = payBe.tryPay(serverPlayer);
        if (!success) {
            return InteractionResult.CONSUME;
        }

        press(level, pos, state);
        return InteractionResult.CONSUME;
    }

    private void press(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state) {
        level.setBlock(pos, state.setValue(POWERED, true), 3);
        updateNeighbors(level, pos);

        level.playSound(null, pos, SoundEvents.WOODEN_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.3F, 0.6F);

        level.scheduleTick(pos, this, PRESS_DURATION_TICKS);
    }

    @Override
    protected void tick(@NotNull BlockState state, @NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull RandomSource random) {
        if (!state.getValue(POWERED)) return;
        level.setBlock(pos, state.setValue(POWERED, false), 3);
        updateNeighbors(level, pos);

        level.playSound(null, pos, SoundEvents.WOODEN_BUTTON_CLICK_OFF, SoundSource.BLOCKS, 0.3F, 0.5F);
    }

    private static void updateNeighbors(@NotNull Level level, @NotNull BlockPos pos) {
        level.updateNeighborsAt(pos, level.getBlockState(pos).getBlock());
        level.updateNeighborsAt(pos.below(), level.getBlockState(pos).getBlock());
    }

    @Override
    public boolean isSignalSource(@NotNull BlockState state) {
        return true;
    }

    @Override
    public int getSignal(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull Direction direction) {
        return state.getValue(POWERED) ? 15 : 0;
    }

    @Override
    public int getDirectSignal(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull Direction direction) {
        return getSignal(state, level, pos, direction);
    }

    @Override
    public void setPlacedBy(Level level, @NotNull BlockPos pos, @NotNull BlockState state, LivingEntity placer, @NotNull ItemStack stack) {
        if (level.isClientSide) return;
        if (!(placer instanceof ServerPlayer player)) return;

        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof PaymentButtonBlockEntity payBe) {
            if (payBe.getOwner() == null) {
                payBe.setOwner(player);
            }
        }
    }
}
