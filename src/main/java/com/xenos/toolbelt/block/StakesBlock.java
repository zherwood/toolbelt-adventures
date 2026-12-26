package com.xenos.toolbelt.block;

import com.xenos.toolbelt.Config;
import com.xenos.toolbelt.camp.CampData;
import com.xenos.toolbelt.camp.Parties;
import com.xenos.toolbelt.camp.SafeZone;
import com.xenos.toolbelt.camp.TentRecord;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.entity.monster.Enemy;

/**
 * Sharpened sticks set out around a camp. Walking into them hurts hostile mobs and slows them. They wear
 * out: every time they hurt something there is a chance they lose a stage, so they last about
 * {@code stakeDurability} hits. They have no collision, so mobs walk straight into them.
 */
public class StakesBlock extends Block {
    /** 0 = fresh, 3 = nearly gone. One more wear step breaks it. */
    public static final IntegerProperty WEAR = IntegerProperty.create("wear", 0, 3);
    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 12, 14);

    public StakesBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WEAR, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WEAR);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Block.canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbour, LevelAccessor level,
                                     BlockPos pos, BlockPos neighbourPos) {
        return dir == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, dir, neighbour, level, pos, neighbourPos);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel server && placer instanceof ServerPlayer player) {
            CampData.get(server).addStake(pos, player.getUUID(), player.getGameProfile().getName());
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        // A change of wear stage is the same block; only forget the placer when it is really gone.
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server) {
            CampData.get(server).removeStake(pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!(level instanceof ServerLevel server) || !(entity instanceof LivingEntity living) || !living.isAlive()) return;
        if (!shouldHurt(server, pos, living)) return;

        living.makeStuckInBlock(state, new Vec3(0.6, 0.8, 0.6));
        // The target's own invulnerability frames limit this to a few hits a second; only real hits wear the stakes.
        if (living.hurt(server.damageSources().cactus(), Config.STAKE_DAMAGE.get())) wear(server, pos, state);
    }

    /** Hostile mobs, except bosses and the exempt list. Players only if the config says so, and never the placer's party. */
    private static boolean shouldHurt(ServerLevel level, BlockPos pos, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            if (!Config.STAKES_HURT_PLAYERS.get() || player.isCreative() || player.isSpectator()) return false;
            TentRecord placer = CampData.get(level).stake(pos);
            return placer == null || !Parties.sameParty(level.getServer(), placer.owner(), placer.ownerName(),
                    player.getUUID(), player.getGameProfile().getName());
        }
        return entity instanceof Enemy && SafeZone.affects(entity);
    }

    private static void wear(ServerLevel level, BlockPos pos, BlockState state) {
        // Four stages, then it breaks: advance one stage with chance 4 / durability, so about `durability` hits in all.
        double chance = Math.min(1.0, 4.0 / Config.STAKE_DURABILITY.get());
        if (level.random.nextDouble() >= chance) return;
        int wear = state.getValue(WEAR);
        if (wear >= 3) {
            level.destroyBlock(pos, false);
        } else {
            level.setBlock(pos, state.setValue(WEAR, wear + 1), Block.UPDATE_ALL);
        }
    }
}
