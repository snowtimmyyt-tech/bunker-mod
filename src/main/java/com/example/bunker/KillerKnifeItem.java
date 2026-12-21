package com.example.bunker;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Every hit leaves a few stains on the floor and nearby walls. */
public class KillerKnifeItem extends Item {
    public KillerKnifeItem(Properties props) {
        super(props);
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!(target.level() instanceof ServerLevel level)) return;
        Block splatter = BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("bunker", "blood_splatter"));
        RandomSource random = level.getRandom();
        BlockPos center = target.blockPosition();
        int wanted = 3 + random.nextInt(3);

        for (int tries = 0; tries < 40 && wanted > 0; tries++) {
            BlockPos p = center.offset(random.nextInt(5) - 2, random.nextInt(3), random.nextInt(5) - 2);
            if (!level.getBlockState(p).isAir()) continue;
            // stick to the floor first, otherwise to a wall
            for (Direction face : new Direction[] {Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
                BlockPos support = p.relative(face.getOpposite());
                BlockState under = level.getBlockState(support);
                if (under.isFaceSturdy(level, support, face)) {
                    level.setBlock(p, splatter.defaultBlockState().setValue(BloodBlock.FACING, face), Block.UPDATE_CLIENTS);
                    wanted--;
                    break;
                }
            }
        }
    }
}
