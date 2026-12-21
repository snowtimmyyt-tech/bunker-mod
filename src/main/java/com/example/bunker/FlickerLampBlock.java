package com.example.bunker;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Every lamp rolls its own random delay after each change, so there is no repeating pattern. */
public class FlickerLampBlock extends Block {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private final boolean broken;

    public FlickerLampBlock(boolean broken, Properties props) {
        super(props);
        this.broken = broken;
        registerDefaultState(stateDefinition.any().setValue(LIT, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!level.isClientSide() && !oldState.is(this)) {
            level.scheduleTick(pos, this, 1 + level.getRandom().nextInt(40));
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean lit = !state.getValue(LIT);
        level.setBlock(pos, state.setValue(LIT, lit), Block.UPDATE_CLIENTS);

        int delay;
        if (random.nextInt(3) == 0) {
            delay = 1 + random.nextInt(4);                      // fast stutter
        } else if (lit) {
            delay = broken ? 2 + random.nextInt(20) : 15 + random.nextInt(120);
        } else {
            delay = broken ? 30 + random.nextInt(160) : 1 + random.nextInt(25);
        }
        level.scheduleTick(pos, this, delay);

        if (random.nextInt(12) == 0) {
            level.playSound(null, pos, SoundEvents.REDSTONE_TORCH_BURNOUT, SoundSource.BLOCKS,
                    0.15F, 1.4F + random.nextFloat() * 0.6F);
        }
    }
}
