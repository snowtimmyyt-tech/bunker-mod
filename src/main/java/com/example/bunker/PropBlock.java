package com.example.bunker;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** All the creepy props. The kind decides what each one does. */
public class PropBlock extends Block {
    public enum Kind { PROP, HOOK, EYES, RADIO, PIPE, VENT, ALARM, GRATE, LOCKER, PHONE, DOLL, STALKER, CANDLES, FUSE }

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty ON = BooleanProperty.create("on");
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private final Kind kind;
    private final double[] box;
    private final boolean solid;

    public PropBlock(Kind kind, double[] box, boolean solid, Properties props) {
        super(props);
        this.kind = kind;
        this.box = box;
        this.solid = solid;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                .setValue(ON, kind == Kind.EYES || kind == Kind.RADIO).setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ON, LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        double x1 = box[0], y1 = box[1], z1 = box[2], x2 = box[3], y2 = box[4], z2 = box[5];
        return switch (state.getValue(FACING)) {
            case EAST -> Block.box(16 - z2, y1, x1, 16 - z1, y2, x2);
            case SOUTH -> Block.box(16 - x2, y1, 16 - z2, 16 - x1, y2, 16 - z1);
            case WEST -> Block.box(z1, y1, 16 - x2, z2, y2, 16 - x1);
            default -> Block.box(x1, y1, z1, x2, y2, z2);
        };
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return solid ? getShape(state, level, pos, context) : Shapes.empty();
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if ((kind == Kind.EYES || kind == Kind.DOLL || kind == Kind.STALKER) && !level.isClientSide() && !oldState.is(this)) {
            level.scheduleTick(pos, this, 10);
        }
    }

    private static void play(Level level, BlockPos pos, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, pos, sound, SoundSource.BLOCKS, volume, pitch);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        boolean server = !level.isClientSide();
        switch (kind) {
            case RADIO -> {
                if (server) level.setBlock(pos, state.cycle(ON), Block.UPDATE_ALL);
            }
            case ALARM -> {
                if (server) {
                    boolean on = !state.getValue(ON);
                    level.setBlock(pos, state.setValue(ON, on).setValue(LIT, false), Block.UPDATE_ALL);
                    if (on) level.scheduleTick(pos, this, 1);
                }
            }
            case PHONE -> {
                if (server && state.getValue(ON)) {
                    level.setBlock(pos, state.setValue(ON, false), Block.UPDATE_ALL);
                    play(level, pos, BunkerSounds.WHISPER, 1.0F, 0.8F);
                }
            }
            case LOCKER -> {
                if (server) play(level, pos, SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, 0.8F, 0.9F);
            }
            default -> {
                return InteractionResult.PASS;
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Phones and lockers act up on their own when somebody is close. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), 16, false) == null) return;
        if (kind == Kind.PHONE && !state.getValue(ON)) {
            level.setBlock(pos, state.setValue(ON, true), Block.UPDATE_ALL);
            level.scheduleTick(pos, this, 1);
        } else if (kind == Kind.LOCKER) {
            play(level, pos, SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, 0.6F, 0.7F);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (kind == Kind.DOLL || kind == Kind.STALKER) {
            // turns toward the closest player, but only while they are looking somewhere else
            Player near = level.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), 12, false);
            if (near != null) {
                double dx = near.getX() - pos.getX() - 0.5, dz = near.getZ() - pos.getZ() - 0.5;
                double length = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
                double looking = -(near.getLookAngle().x * dx + near.getLookAngle().z * dz) / length;
                Direction toward = Math.abs(dx) > Math.abs(dz)
                        ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
                if (looking < 0.2 && toward != state.getValue(FACING)) {
                    level.setBlock(pos, state.setValue(FACING, toward), Block.UPDATE_ALL);
                    play(level, pos, BunkerSounds.WHISPER, 0.3F, 1.6F);
                }
                // stalkers also creep one step closer, but only while nobody is looking at them
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (kind == Kind.STALKER && looking < 0.15 && distance > 2.5 && distance < 14 && random.nextInt(4) == 0) {
                    Direction step = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
                    BlockPos target = pos.relative(step);
                    if (level.getBlockState(target).isAir() && !level.getBlockState(target.below()).isAir()) {
                        level.setBlock(target, state.setValue(FACING, step), Block.UPDATE_ALL);
                        level.removeBlock(pos, false);
                        level.scheduleTick(target, this, 10);
                        play(level, target, BunkerSounds.CREAK_OPEN, 0.25F, 1.5F);
                        return;
                    }
                }
            }
            level.scheduleTick(pos, this, 10);
        } else if (kind == Kind.EYES) {
            // the eyes shut when you get close and open again after you back away
            Player near = level.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), state.getValue(ON) ? 5 : 9, false);
            boolean open = near == null && (state.getValue(ON) || random.nextInt(8) == 0);
            if (open != state.getValue(ON)) level.setBlock(pos, state.setValue(ON, open), Block.UPDATE_ALL);
            level.scheduleTick(pos, this, 10);
        } else if (kind == Kind.ALARM && state.getValue(ON)) {
            boolean lit = !state.getValue(LIT);
            level.setBlock(pos, state.setValue(LIT, lit), Block.UPDATE_ALL);
            if (lit) play(level, pos, BunkerSounds.SIREN, 0.8F, 1.0F);
            level.scheduleTick(pos, this, 14);
        } else if (kind == Kind.PHONE && state.getValue(ON)) {
            play(level, pos, BunkerSounds.RING, 0.9F, 1.0F);
            if (random.nextInt(7) == 0) {
                level.setBlock(pos, state.setValue(ON, false), Block.UPDATE_ALL);   // gave up
            } else {
                level.scheduleTick(pos, this, 60);
            }
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + 0.5, y = pos.getY() + 0.5, z = pos.getZ() + 0.5;
        switch (kind) {
            case RADIO -> {
                if (state.getValue(ON) && random.nextInt(2) == 0) {
                    level.playLocalSound(x, y, z, BunkerSounds.STATIC, SoundSource.BLOCKS, 0.3F, 0.8F + random.nextFloat() * 0.4F, false);
                }
            }
            case GRATE -> {
                if (random.nextInt(8) == 0) {
                    level.playLocalSound(x, y, z, BunkerSounds.WHISPER, SoundSource.BLOCKS, 0.6F, 0.6F + random.nextFloat() * 0.5F, false);
                }
            }
            case PIPE -> {
                level.addParticle(ParticleTypes.DRIPPING_DRIPSTONE_WATER, x, pos.getY() + 0.55, z, 0, 0, 0);
                if (random.nextInt(3) == 0) {
                    level.playLocalSound(x, y, z, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, SoundSource.BLOCKS, 0.7F, 0.6F + random.nextFloat() * 0.5F, false);
                }
            }
            case VENT -> {
                for (int i = 0; i < 6; i++) {
                    level.addParticle(ParticleTypes.CLOUD, x + random.nextDouble() * 0.4 - 0.2, pos.getY() + 0.2,
                            z + random.nextDouble() * 0.4 - 0.2, 0, 0.05 + random.nextDouble() * 0.05, 0);
                }
                if (random.nextInt(3) == 0) {
                    level.playLocalSound(x, y, z, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.2F, 0.5F, false);
                }
            }
            case CANDLES -> {
                level.addParticle(ParticleTypes.SMOKE, x + random.nextDouble() * 0.3 - 0.15, pos.getY() + 0.85, z, 0, 0.01, 0);
            }
            case FUSE -> {
                if (random.nextInt(3) == 0) {
                    for (int i = 0; i < 8; i++) {
                        level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, y, z,
                                random.nextDouble() - 0.5, random.nextDouble() - 0.5, random.nextDouble() - 0.5);
                    }
                    level.playLocalSound(x, y, z, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.25F, 1.9F, false);
                }
            }
            case HOOK -> {
                if (random.nextInt(15) == 0) {
                    level.playLocalSound(x, y, z, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.08F, 1.7F, false);
                }
            }
            default -> {
            }
        }
    }
}
