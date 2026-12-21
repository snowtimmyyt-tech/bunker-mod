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

/** One piece of a square door. COL and ROW say where this piece sits, so the whole door can be found. */
public class BunkerDoorBlock extends Block {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final IntegerProperty COL = IntegerProperty.create("col", 0, 7);
    public static final IntegerProperty ROW = IntegerProperty.create("row", 0, 7);

    public BunkerDoorBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                .setValue(OPEN, false).setValue(COL, 0).setValue(ROW, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN, COL, ROW);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean northSouth = state.getValue(FACING).getAxis() == Direction.Axis.Z;
        // Open doors keep a small clickable handle on the first column so they can be closed again.
        if (state.getValue(OPEN)) {
            if (state.getValue(COL) != 0) return Shapes.empty();
            Direction left = state.getValue(FACING).getClockWise();
            return switch (left) {
                case WEST -> Block.box(0, 0, 6, 2, 16, 10);
                case EAST -> Block.box(14, 0, 6, 16, 16, 10);
                case NORTH -> Block.box(6, 0, 0, 10, 16, 2);
                default -> Block.box(6, 0, 14, 10, 16, 16);
            };
        }
        return northSouth ? Block.box(0, 0, 6, 16, 16, 10) : Block.box(6, 0, 0, 10, 16, 16);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(OPEN) ? Shapes.empty() : getShape(state, level, pos, context);
    }

    /** Now and then, something knocks from the other side of a closed door. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(OPEN) && state.getValue(COL) == 0 && state.getValue(ROW) == 0) {
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Player player = level.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), 16, false);
        if (player == null || state.getValue(OPEN)) return;

        Direction facing = state.getValue(FACING);
        double side = (player.getX() - pos.getX() - 0.5) * facing.getStepX()
                + (player.getZ() - pos.getZ() - 0.5) * facing.getStepZ();
        BlockPos behind = pos.relative(side >= 0 ? facing.getOpposite() : facing, 2);
        level.playSound(null, behind, SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, SoundSource.BLOCKS,
                0.5F + random.nextFloat() * 0.4F, 0.5F + random.nextFloat() * 0.2F);
        if (random.nextInt(3) != 0) {
            level.scheduleTick(pos, this, 6 + random.nextInt(20));
        }
    }

    /** All positions of the 8x8 grid that really belong to the same door as this piece. */
    private void forEachPart(Level level, BlockPos pos, BlockState state, java.util.function.BiConsumer<BlockPos, BlockState> action) {
        Direction facing = state.getValue(FACING);
        Direction right = facing.getCounterClockWise();
        BlockPos origin = pos.relative(right, -state.getValue(COL)).below(state.getValue(ROW));
        for (int c = 0; c < 8; c++) {
            for (int r = 0; r < 8; r++) {
                BlockPos p = origin.relative(right, c).above(r);
                BlockState other = level.getBlockState(p);
                if (other.is(this) && other.getValue(FACING) == facing
                        && other.getValue(COL) == c && other.getValue(ROW) == r) {
                    action.accept(p, other);
                }
            }
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            boolean open = !state.getValue(OPEN);
            forEachPart(level, pos, state, (p, s) -> level.setBlock(p, s.setValue(OPEN, open), Block.UPDATE_CLIENTS));
            level.playSound(null, pos, open ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE,
                    SoundSource.BLOCKS, 1.0F, 0.45F + level.getRandom().nextFloat() * 0.15F);
            level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.25F, 0.5F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        forEachPart(level, pos, state, (p, s) -> level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL));
    }
}
