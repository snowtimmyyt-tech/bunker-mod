package com.example.bunker;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A one wide hinged door that swings in jerky steps. STAGE 0 is shut and 4 is fully open. */
public class CreakyDoorBlock extends Block {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final IntegerProperty ROW = IntegerProperty.create("row", 0, 4);
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 4);

    private final int height;

    public CreakyDoorBlock(int height, Properties props) {
        super(props);
        this.height = height;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                .setValue(OPEN, false).setValue(ROW, 0).setValue(STAGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN, ROW, STAGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING);
        if (state.getValue(STAGE) < 2) {
            return facing.getAxis() == Direction.Axis.Z ? Block.box(0, 0, 6, 16, 16, 10) : Block.box(6, 0, 0, 10, 16, 16);
        }
        return switch (facing) {   // thin edge by the hinge
            case EAST -> Block.box(0, 0, 0, 8, 16, 2);
            case SOUTH -> Block.box(14, 0, 0, 16, 16, 8);
            case WEST -> Block.box(8, 0, 14, 16, 16, 16);
            default -> Block.box(0, 0, 8, 2, 16, 16);
        };
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(STAGE) < 2 ? getShape(state, level, pos, context) : Shapes.empty();
    }

    private void forEachPart(Level level, BlockPos pos, BlockState state, java.util.function.BiConsumer<BlockPos, BlockState> action) {
        BlockPos bottom = pos.below(state.getValue(ROW));
        for (int r = 0; r < height; r++) {
            BlockState other = level.getBlockState(bottom.above(r));
            if (other.is(this) && other.getValue(ROW) == r && other.getValue(FACING) == state.getValue(FACING)) {
                action.accept(bottom.above(r), other);
            }
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            boolean open = !state.getValue(OPEN);
            forEachPart(level, pos, state, (p, s) -> level.setBlock(p, s.setValue(OPEN, open), Block.UPDATE_CLIENTS));
            level.scheduleTick(pos.below(state.getValue(ROW)), this, 6);
            level.playSound(null, pos, open ? BunkerSounds.CREAK_OPEN : BunkerSounds.CREAK_CLOSE, SoundSource.BLOCKS,
                    1.0F, 0.9F + level.getRandom().nextFloat() * 0.2F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int stage = state.getValue(STAGE);
        int target = state.getValue(OPEN) ? 4 : 0;
        if (stage == target) return;
        int next = stage + Integer.signum(target - stage);
        forEachPart(level, pos, state, (p, s) -> level.setBlock(p, s.setValue(STAGE, next), Block.UPDATE_CLIENTS));
        if (next != target) {
            level.scheduleTick(pos, this, 6 + random.nextInt(12));   // uneven, like a stiff hinge
        } else if (next == 0) {
            level.playSound(null, pos, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.8F, 0.6F);
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        forEachPart(level, pos, state, (p, s) -> level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL));
    }
}
