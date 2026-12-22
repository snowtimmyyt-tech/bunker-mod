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

/**
 * A sliding door of any width x height (1..10). Each piece knows its column and row, so the whole door can be found.
 * Width 1 has no column property and height 1 has no row property (a property needs at least two values).
 */
public class WideDoorBlock extends Block {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final IntegerProperty[] COL = new IntegerProperty[11];     // indexed by width
    public static final IntegerProperty[] ROW = new IntegerProperty[11];     // indexed by height
    public static final IntegerProperty[] SLIDE = new IntegerProperty[11];   // indexed by height, 0 = shut, 4 * height = open
    static {
        for (int n = 1; n <= 10; n++) {
            if (n > 1) {
                COL[n] = IntegerProperty.create("col", 0, n - 1);
                ROW[n] = IntegerProperty.create("row", 0, n - 1);
            }
            SLIDE[n] = IntegerProperty.create("slide", 0, 4 * n);
        }
    }

    private static final int TICKS_PER_STEP = 4;
    private static int buildingW;
    private static int buildingH;
    private final int doorW;
    private final int doorH;

    private WideDoorBlock(Properties props) {
        super(props);
        this.doorW = buildingW;
        this.doorH = buildingH;
        BlockState base = stateDefinition.any().setValue(AXIS, Direction.Axis.Z).setValue(OPEN, false).setValue(SLIDE[doorH], 0);
        if (doorW > 1) base = base.setValue(COL[doorW], 0);
        if (doorH > 1) base = base.setValue(ROW[doorH], 0);
        registerDefaultState(base);
    }

    public static WideDoorBlock create(int width, int height, Properties props) {
        buildingW = width;
        buildingH = height;
        return new WideDoorBlock(props);
    }

    private int col(BlockState s) {
        return doorW > 1 ? s.getValue(COL[doorW]) : 0;
    }

    private int row(BlockState s) {
        return doorH > 1 ? s.getValue(ROW[doorH]) : 0;
    }

    /** Direction in which the column number grows. */
    private static Direction right(Direction.Axis axis) {
        return axis == Direction.Axis.Z ? Direction.EAST : Direction.SOUTH;
    }

    public BlockState piece(Direction.Axis axis, int col, int row) {
        BlockState s = defaultBlockState().setValue(AXIS, axis);
        if (doorW > 1) s = s.setValue(COL[doorW], col);
        if (doorH > 1) s = s.setValue(ROW[doorH], row);
        return s;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, OPEN, SLIDE[buildingH]);
        if (buildingW > 1) builder.add(COL[buildingW]);
        if (buildingH > 1) builder.add(ROW[buildingH]);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean zAxis = state.getValue(AXIS) == Direction.Axis.Z;
        int slide = state.getValue(SLIDE[doorH]);
        int k = row(state) - slide / 4;
        if (k >= 0) {
            int bottom = k == 0 ? (slide % 4) * 4 : 0;
            return zAxis ? Block.box(0, bottom, 6, 16, 16, 10) : Block.box(6, bottom, 0, 10, 16, 16);
        }
        if (slide != 4 * doorH || col(state) != 0) return Shapes.empty();
        return zAxis ? Block.box(14, 0, 6, 16, 16, 10) : Block.box(6, 0, 14, 10, 16, 16);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(SLIDE[doorH]) == 4 * doorH ? Shapes.empty() : getShape(state, level, pos, context);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(OPEN) && state.getValue(SLIDE[doorH]) == 0 && col(state) == 0 && row(state) == 0) {
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int slide = state.getValue(SLIDE[doorH]);
        int target = state.getValue(OPEN) ? 4 * doorH : 0;
        if (slide != target) {
            int next = slide + Integer.signum(target - slide);
            forEachPart(level, pos, state, (p, s) -> level.setBlock(p, s.setValue(SLIDE[doorH], next), Block.UPDATE_CLIENTS));
            if (next == target) {
                level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.5F, 0.5F);
            } else {
                if (next % 2 == 0) level.playSound(null, pos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.35F, 0.5F);
                level.scheduleTick(pos, this, TICKS_PER_STEP);
            }
            return;
        }
        Player player = level.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), 16, false);
        if (player == null || state.getValue(OPEN)) return;

        Direction.Axis axis = state.getValue(AXIS);
        Direction through = axis == Direction.Axis.Z ? Direction.SOUTH : Direction.EAST;
        double side = (player.getX() - pos.getX() - 0.5) * through.getStepX() + (player.getZ() - pos.getZ() - 0.5) * through.getStepZ();
        BlockPos behind = pos.relative(side >= 0 ? through.getOpposite() : through, 2);
        level.playSound(null, behind, SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, SoundSource.BLOCKS,
                0.5F + random.nextFloat() * 0.4F, 0.5F + random.nextFloat() * 0.2F);
        if (random.nextInt(3) != 0) level.scheduleTick(pos, this, 6 + random.nextInt(20));
    }

    private void forEachPart(Level level, BlockPos pos, BlockState state, java.util.function.BiConsumer<BlockPos, BlockState> action) {
        Direction.Axis axis = state.getValue(AXIS);
        Direction right = right(axis);
        BlockPos origin = pos.relative(right, -col(state)).below(row(state));
        for (int c = 0; c < doorW; c++) {
            for (int r = 0; r < doorH; r++) {
                BlockPos p = origin.relative(right, c).above(r);
                BlockState other = level.getBlockState(p);
                if (other.is(this) && other.getValue(AXIS) == axis && col(other) == c && row(other) == r) action.accept(p, other);
            }
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            boolean open = !state.getValue(OPEN);
            forEachPart(level, pos, state, (p, s) -> {
                level.setBlock(p, s.setValue(OPEN, open), Block.UPDATE_CLIENTS);
                if (col(s) == 0 && row(s) == 0) level.scheduleTick(p, this, TICKS_PER_STEP);
            });
            level.playSound(null, pos, open ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 1.0F, 0.5F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        forEachPart(level, pos, state, (p, s) -> level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL));
    }

    public static Direction rightOf(Direction.Axis axis) {
        return right(axis);
    }
}
