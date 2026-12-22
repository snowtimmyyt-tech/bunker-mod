package com.example.bunker;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A pale figure that only ever moves while nobody is looking at it. Put one behind observation glass. */
public class SubjectBlock extends Block {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty POSE = IntegerProperty.create("pose", 0, 3);

    public SubjectBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POSE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POSE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Block.box(3, 0, 3, 13, 16, 13);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!level.isClientSide() && !oldState.is(this)) level.scheduleTick(pos, this, 20);
    }

    static boolean isLookingAt(Player player, BlockPos pos) {
        Vec3 to = Vec3.atCenterOf(pos).subtract(player.getEyePosition());
        double length = to.length();
        return length < 1.5 || to.scale(1.0 / length).dot(player.getLookAngle()) > 0.45;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean seen = false;
        Player closest = null;
        double closestDistance = 1e9;
        for (Player player : level.players()) {
            double distance = Math.sqrt(player.blockPosition().distSqr(pos));
            if (distance > 40) continue;
            if (distance < closestDistance) {
                closestDistance = distance;
                closest = player;
            }
            if (distance < 28 && isLookingAt(player, pos)) seen = true;
        }
        int pose = state.getValue(POSE);
        if (closest == null) {
            if (pose != 0) level.setBlock(pos, state.setValue(POSE, 0), Block.UPDATE_ALL);
        } else if (!seen && closestDistance < 16 && random.nextInt(3) == 0) {
            if (pose < 3) {
                level.setBlock(pos, state.setValue(POSE, pose + 1), Block.UPDATE_ALL);
                level.playSound(null, pos, BunkerSounds.CREAK_OPEN, SoundSource.BLOCKS, 0.2F, 1.8F);
            } else if (closestDistance < 6) {
                // pressed against the glass and you looked away: that is the scare
                closest.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0, false, false));
                level.playSound(null, closest.blockPosition(), BunkerSounds.HEARTBEAT, SoundSource.AMBIENT, 1.0F, 1.1F);
                level.playSound(null, pos, BunkerSounds.WHISPER, SoundSource.BLOCKS, 0.8F, 0.7F);
                level.setBlock(pos, state.setValue(POSE, 0), Block.UPDATE_ALL);
            }
        }
        level.scheduleTick(pos, this, 20);
    }
}
