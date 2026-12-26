package com.xenos.toolbelt.block;

import com.xenos.toolbelt.camp.Camps;
import com.xenos.toolbelt.camp.CampData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A one-block A-frame tent. Using it inside a camp opens the camp menu. It remembers who placed it
 * (in the level's camp data) so it can be that player's respawn point.
 */
public class TentBlock extends Block {
    /** The axis the tent's open ends face along. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

    private static final VoxelShape SHAPE_Z = buildShape(false);
    private static final VoxelShape SHAPE_X = buildShape(true);

    public TentBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Z));
    }

    /** Four stepped bands, hollow in the middle, open at both ends. Matches the model. */
    private static VoxelShape buildShape(boolean swapXZ) {
        VoxelShape shape = Shapes.empty();
        for (int band = 0; band < 4; band++) {
            double y1 = band * 3, y2 = y1 + 3;
            double leftFrom = band * 2, leftTo = leftFrom + 2;
            double rightFrom = 16 - leftTo, rightTo = 16 - leftFrom;
            // On the top band the two walls meet in the middle, forming the ridge.
            shape = Shapes.or(shape, box(swapXZ, leftFrom, y1, leftTo, y2), box(swapXZ, rightFrom, y1, rightTo, y2));
        }
        return shape;
    }

    private static VoxelShape box(boolean swapXZ, double x1, double y1, double x2, double y2) {
        return swapXZ ? Block.box(0, y1, x1, 16, y2, x2) : Block.box(x1, y1, 0, x2, y2, 16);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getAxis());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? SHAPE_X : SHAPE_Z;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel server && placer instanceof ServerPlayer player) {
            CampData.get(server).addTent(pos, player.getUUID(), player.getGameProfile().getName());
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server) {
            CampData.get(server).removeTent(pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer sp) {
            Camps.useTent(sp, server, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
