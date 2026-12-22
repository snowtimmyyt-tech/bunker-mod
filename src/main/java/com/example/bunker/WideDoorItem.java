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

/** Places a door of any width x height. The door lies along the way the player faces. */
public class WideDoorItem extends Item {
    private final WideDoorBlock door;
    private final int width;
    private final int height;

    public WideDoorItem(Block door, int width, int height, Properties props) {
        super(props);
        this.door = (WideDoorBlock) door;
        this.width = width;
        this.height = height;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos base = context.getClickedPos().relative(context.getClickedFace());
        Direction facing = context.getHorizontalDirection();
        Direction.Axis axis = facing.getAxis();
        Direction right = WideDoorBlock.rightOf(axis);
        BlockPos origin = base.relative(right, -((width - 1) / 2));

        List<BlockPos> spots = new ArrayList<>();
        for (int r = 0; r < height; r++) {
            for (int c = 0; c < width; c++) {
                BlockPos p = origin.relative(right, c).above(r);
                if (level.isOutsideBuildHeight(p) || !level.getBlockState(p).canBeReplaced()) return InteractionResult.FAIL;
                spots.add(p);
            }
        }
        if (!level.isClientSide()) {
            for (int i = 0; i < spots.size(); i++) {
                level.setBlock(spots.get(i), door.piece(axis, i % width, i / width), Block.UPDATE_CLIENTS);
            }
            level.playSound(null, base, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.6F, 0.6F);
            context.getItemInHand().consume(1, context.getPlayer());
        }
        return InteractionResult.SUCCESS;
    }
}
