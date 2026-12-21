package com.example.bunker;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

public class CreakyDoorItem extends Item {
    private final Block door;
    private final int height;

    public CreakyDoorItem(Block door, int height, Properties props) {
        super(props);
        this.door = door;
        this.height = height;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos base = context.getClickedPos().relative(context.getClickedFace());
        Direction facing = context.getHorizontalDirection().getOpposite();
        for (int r = 0; r < height; r++) {
            BlockPos p = base.above(r);
            if (level.isOutsideBuildHeight(p) || !level.getBlockState(p).canBeReplaced()) return InteractionResult.FAIL;
        }
        if (!level.isClientSide()) {
            for (int r = 0; r < height; r++) {
                level.setBlock(base.above(r), door.defaultBlockState().setValue(CreakyDoorBlock.FACING, facing)
                        .setValue(CreakyDoorBlock.ROW, r), Block.UPDATE_CLIENTS);
            }
            context.getItemInHand().consume(1, context.getPlayer());
        }
        return InteractionResult.SUCCESS;
    }
}
