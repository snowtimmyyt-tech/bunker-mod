package com.example.bunker;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

public class BunkerDoorItem extends Item {
    private final Block door;
    private final int size;

    public BunkerDoorItem(Block door, int size, Properties props) {
        super(props);
        this.door = door;
        this.size = size;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos base = context.getClickedPos().relative(context.getClickedFace());
        Direction facing = context.getHorizontalDirection().getOpposite();
        Direction right = facing.getCounterClockWise();
        BlockPos origin = base.relative(right, -((size - 1) / 2));

        List<BlockPos> spots = new ArrayList<>();
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                BlockPos p = origin.relative(right, c).above(r);
                if (level.isOutsideBuildHeight(p) || !level.getBlockState(p).canBeReplaced()) {
                    return InteractionResult.FAIL;   // not enough room
                }
                spots.add(p);
            }
        }

        if (!level.isClientSide()) {
            for (int i = 0; i < spots.size(); i++) {
                level.setBlock(spots.get(i), door.defaultBlockState()
                        .setValue(BunkerDoorBlock.FACING, facing)
                        .setValue(BunkerDoorBlock.COL, i % size)
                        .setValue(BunkerDoorBlock.ROW, i / size), Block.UPDATE_CLIENTS);
            }
            level.playSound(null, base, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.6F, 0.6F);
            context.getItemInHand().consume(1, context.getPlayer());
        }
        return InteractionResult.SUCCESS;
    }
}
