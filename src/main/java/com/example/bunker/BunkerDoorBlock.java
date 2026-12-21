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
    // one set of properties per door size, so small doors don't carry unused block states
    public static final IntegerProperty[] COL = new IntegerProperty[9];
    public static final IntegerProperty[] ROW = new IntegerProperty[9];
    public static final IntegerProperty[] SLIDE = new IntegerProperty[9];   // 0 = shut, 4 * size = fully up
    static {
        for (int n = 2; n <= 8; n++) {
            COL[n] = IntegerProperty.create("col", 0, n - 1);
            ROW[n] = IntegerProperty.create("row", 0, n - 1);
            SLIDE[n] = IntegerProperty.create("slide", 0, 4 * n);
        }
    }

    private static final int TICKS_PER_STEP = 4;
    private static int building;   // the size being constructed; read before the constructor body runs
    private final int size;

    private BunkerDoorBlock(Properties props) {
        super(props);
        this.size = building;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                .setValue(OPEN, false).setValue(COL[size], 0).setValue(ROW[size], 0).setValue(SLIDE[size], 0));
    }

    public static BunkerDoorBlock create(int size, Properties props) {
        building = size;
        return new BunkerDoorBlock(props);
    }

    /** The state for one piece of a shut door. */
    public BlockState piece(Direction facing, int col, int row) {
        return defaultBlockState().setValue(FACING, facing).setValue(COL[size], col).setValue(ROW[size], row);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN, COL[building], ROW[building], SLIDE[building]);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean northSouth = state.getValue(FACING).getAxis() == Direction.Axis.Z;
        int slide = state.getValue(SLIDE[size]);
        int k = state.getValue(ROW[size]) - slide / 4;
        if (k >= 0) {
            int bottom = k == 0 ? (slide % 4) * 4 : 0;
            return northSouth ? Block.box(0, bottom, 6, 16, 16, 10) : Block.box(6, bottom, 0, 10, 16, 16);
        }
        // A fully open door keeps a thin handle on the first column so it can be closed again.
        if (slide != 4 * size || state.getValue(COL[size]) != 0) return Shapes.empty();
        return switch (state.getValue(FACING).getClockWise()) {
            case WEST -> Block.box(0, 0, 6, 2, 16, 10);
            case EAST -> Block.box(14, 0, 6, 16, 16, 10);
            case NORTH -> Block.box(6, 0, 0, 10, 16, 2);
            default -> Block.box(6, 0, 14, 10, 16, 16);
        };
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(SLIDE[size]) == 4 * size ? Shapes.empty() : getShape(state, level, pos, context);
    }

    /** Now and then, something knocks from the other side of a closed door. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(OPEN) && state.getValue(SLIDE[size]) == 0
                && state.getValue(COL[size]) == 0 && state.getValue(ROW[size]) == 0) {
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int slide = state.getValue(SLIDE[size]);
        int target = state.getValue(OPEN) ? 4 * size : 0;
        if (slide != target) {
            int next = slide + Integer.signum(target - slide);
            forEachPart(level, pos, state, (p, s) -> level.setBlock(p, s.setValue(SLIDE[size], next), Block.UPDATE_CLIENTS));
            if (next == target) {
                level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.5F, 0.5F);
            } else {
                if (next % 2 == 0) {
                    level.playSound(null, pos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.35F, 0.5F);
                }
                level.scheduleTick(pos, this, TICKS_PER_STEP);
            }
            return;
        }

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

    /** All positions of the door that really belong to the same door as this piece. */
    private void forEachPart(Level level, BlockPos pos, BlockState state, java.util.function.BiConsumer<BlockPos, BlockState> action) {
        Direction facing = state.getValue(FACING);
        Direction right = facing.getCounterClockWise();
        BlockPos origin = pos.relative(right, -state.getValue(COL[size])).below(state.getValue(ROW[size]));
        for (int c = 0; c < size; c++) {
            for (int r = 0; r < size; r++) {
                BlockPos p = origin.relative(right, c).above(r);
                BlockState other = level.getBlockState(p);
                if (other.is(this) && other.getValue(FACING) == facing
                        && other.getValue(COL[size]) == c && other.getValue(ROW[size]) == r) {
                    action.accept(p, other);
                }
            }
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            boolean open = !state.getValue(OPEN);
            forEachPart(level, pos, state, (p, s) -> {
                level.setBlock(p, s.setValue(OPEN, open), Block.UPDATE_CLIENTS);
                if (s.getValue(COL[size]) == 0 && s.getValue(ROW[size]) == 0) {
                    level.scheduleTick(p, this, TICKS_PER_STEP);   // the bottom corner drives the motion
                }
            });
            level.playSound(null, pos, open ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE,
                    SoundSource.BLOCKS, 1.0F, 0.5F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        forEachPart(level, pos, state, (p, s) -> level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL));
    }
}
