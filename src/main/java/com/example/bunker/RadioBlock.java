package com.example.bunker;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Old radio: first click switches it on, the next clicks open the station tuner. */
public class RadioBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty ON = BooleanProperty.create("on");
    public final VoxelShape shape;

    public final boolean modern;

    public RadioBlock(boolean modern, Properties props) {
        this(modern, 1.0F, props);
    }

    public RadioBlock(boolean modern, float scale, Properties props) {
        super(props);
        this.modern = modern;
        this.shape = BunkerShapes.scaled(new double[]{1, 0, 3, 15, 10, 13}, scale);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ON, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ON);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RadioBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (!level.isClientSide() || type != BunkerMod.radioEntity) return null;
        return (BlockEntityTicker<T>) (BlockEntityTicker<RadioBlockEntity>) (l, pos, s, radio) -> {
            WireView.register(radio);
            RadioPlayers.touch(radio);
        };
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }

    @Override
    protected InteractionResult useItemOn(net.minecraft.world.item.ItemStack stack, BlockState state, Level level, BlockPos pos,
                                          Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        // Let the Speaker Connector handle the click instead of opening the radio screen.
        if (stack.getItem() instanceof SpeakerConnectorItem) return InteractionResult.PASS;
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && !state.getValue(ON)) {
            level.setBlock(pos, state.setValue(ON, true), Block.UPDATE_ALL);
            level.scheduleTick(pos, this, 100);
            level.playSound(null, pos, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 0.6F, 1.4F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!level.isClientSide() && state.getValue(ON) && !oldState.is(this)) level.scheduleTick(pos, this, 100);
    }

    /** A radio that is on but has no station mumbles an old voice log now and then. */
    @Override
    protected void tick(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(ON)) return;
        if (level.getBlockEntity(pos) instanceof RadioBlockEntity radio && radio.url().isEmpty() && random.nextInt(3) == 0) {
            var log = BunkerSounds.LOGS[random.nextInt(BunkerSounds.LOGS.length)];
            level.playSound(null, pos, log, SoundSource.BLOCKS, 1.4F, 1.0F);
            radio.pruneSpeakers();
            for (BlockPos speaker : radio.speakers()) level.playSound(null, speaker, log, SoundSource.BLOCKS, 1.2F, 1.0F);
        }
        level.scheduleTick(pos, this, 120 + random.nextInt(160));
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(ON) && random.nextInt(14) == 0) {
            level.addParticle(ParticleTypes.NOTE, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, random.nextInt(24) / 24.0, 0, 0);
        }
    }
}
