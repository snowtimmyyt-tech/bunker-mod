package com.example.bunker;

import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A speaker that sticks to a wall, ceiling or floor. Link it to a radio with the Speaker Connector. */
public class SpeakerBlock extends Block {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    private final VoxelShape[] shapes = new VoxelShape[6];

    /** Footprint x1..x2, z1..z2 and height y2 are given for a speaker sitting on the floor (facing up). */
    public SpeakerBlock(double x1, double z1, double x2, double y2, double z2, Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
        double y1 = 0;
        shapes[Direction.UP.ordinal()] = Block.box(x1, y1, z1, x2, y2, z2);
        shapes[Direction.DOWN.ordinal()] = Block.box(x1, 16 - y2, z1, x2, 16 - y1, z2);
        shapes[Direction.NORTH.ordinal()] = Block.box(x1, z1, 16 - y2, x2, z2, 16 - y1);
        shapes[Direction.SOUTH.ordinal()] = Block.box(16 - x2, z1, y1, 16 - x1, z2, y2);
        shapes[Direction.EAST.ordinal()] = Block.box(y1, z1, x1, y2, z2, x2);
        shapes[Direction.WEST.ordinal()] = Block.box(16 - y2, z1, 16 - x2, 16 - y1, z2, 16 - x1);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, net.minecraft.core.BlockPos pos, CollisionContext context) {
        return shapes[state.getValue(FACING).ordinal()];
    }
}
