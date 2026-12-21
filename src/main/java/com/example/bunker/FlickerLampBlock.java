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

import java.util.Map;
import java.util.WeakHashMap;

/** Every lamp rolls its own random delay after each change, so there is no repeating pattern. */
public class FlickerLampBlock extends Block {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private final boolean broken;

    public FlickerLampBlock(boolean broken, Properties props) {
        super(props);
        this.broken = broken;
        registerDefaultState(stateDefinition.any().setValue(LIT, true));
    }

    private static final Map<ServerLevel, Blackout> BLACKOUTS = new WeakHashMap<>();

    private static final class Blackout {
        final BlockPos center;
        final long until;
        boolean banged;

        Blackout(BlockPos center, long until) {
            this.center = center;
            this.until = until;
        }

        boolean covers(BlockPos p) {
            return Math.abs(p.getX() - center.getX()) <= 12 && Math.abs(p.getY() - center.getY()) <= 6
                    && Math.abs(p.getZ() - center.getZ()) <= 12;
        }
    }

    /** Kills every lamp around the center at once. */
    private static void blackout(ServerLevel level, BlockPos center, long until) {
        BLACKOUTS.put(level, new Blackout(center.immutable(), until));
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-12, -6, -12), center.offset(12, 6, 12))) {
            BlockState other = level.getBlockState(p);
            if (other.getBlock() instanceof FlickerLampBlock && other.getValue(LIT)) {
                level.setBlock(p, other.setValue(LIT, false), Block.UPDATE_CLIENTS);
            }
        }
        level.playSound(null, center, SoundEvents.REDSTONE_TORCH_BURNOUT, SoundSource.BLOCKS, 1.0F, 0.5F);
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
        long now = level.getGameTime();
        Blackout out = BLACKOUTS.get(level);
        if (out != null && out.covers(pos)) {
            if (now < out.until) {
                level.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_CLIENTS);
                level.scheduleTick(pos, this, (int) (out.until - now) + 1 + random.nextInt(8));
                return;
            }
            if (!out.banged) {
                out.banged = true;   // one bang after the silence
                level.playSound(null, out.center, SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, SoundSource.BLOCKS, 1.5F, 0.5F);
            }
        }
        if ((out == null || now > out.until + 900) && random.nextInt(150) == 0
                && level.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), 16, false) != null) {
            blackout(level, pos, now + 80 + random.nextInt(60));
            level.scheduleTick(pos, this, (int) (BLACKOUTS.get(level).until - now) + 1);
            return;
        }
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
