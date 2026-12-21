package com.example.bunker;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Right-click the ground to build a bunker with a cell at the back. Creative only. */
public class BunkerBuilderItem extends Item {
    public BunkerBuilderItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null || !player.hasInfiniteMaterials()) return InteractionResult.FAIL;

        Direction forward = context.getHorizontalDirection();
        Plan plan = new Plan(level, context.getClickedPos(), forward);

        // never destroy chests, furnaces and the like, or unbreakable blocks
        for (int r = 0; r <= 8; r++) {
            for (int u = 0; u <= 5; u++) {
                for (int f = 0; f <= 14; f++) {
                    BlockPos p = plan.at(r, u, f);
                    if (level.isOutsideBuildHeight(p) || level.getBlockEntity(p) != null
                            || level.getBlockState(p).getDestroySpeed(level, p) < 0) {
                        if (!level.isClientSide()) {
                            player.sendOverlayMessage(Component.literal("Can't build here: something important is in the way"));
                        }
                        return InteractionResult.FAIL;
                    }
                }
            }
        }
        if (level.isClientSide()) return InteractionResult.SUCCESS;

        plan.shell();
        plan.furnish();
        level.playSound(null, context.getClickedPos(), SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 1.0F, 0.5F);
        return InteractionResult.SUCCESS;
    }

    /** Positions are given as r (left to right), u (up) and f (away from the player). */
    private static final class Plan {
        private final Level level;
        private final BlockPos start;
        private final Direction forward;
        private final Direction right;
        private final Direction back;

        Plan(Level level, BlockPos start, Direction forward) {
            this.level = level;
            this.start = start;
            this.forward = forward;
            this.right = forward.getClockWise();
            this.back = forward.getOpposite();
        }

        BlockPos at(int r, int u, int f) {
            return start.relative(right, r - 4).above(u).relative(forward, f);
        }

        private static BlockState mod(String name) {
            return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("bunker", name)).defaultBlockState();
        }

        private void set(int r, int u, int f, BlockState state) {
            level.setBlock(at(r, u, f), state, Block.UPDATE_CLIENTS);
        }

        void shell() {
            for (int r = 0; r <= 8; r++) {
                for (int u = 0; u <= 5; u++) {
                    for (int f = 0; f <= 14; f++) {
                        boolean edge = r == 0 || r == 8 || u == 5 || f == 0 || f == 14;
                        if (u == 0) {
                            set(r, u, f, mod("rusty_floor"));
                        } else if (edge) {
                            int roll = level.getRandom().nextInt(10);
                            set(r, u, f, mod(roll == 0 ? "bloody_concrete" : roll <= 2 ? "cracked_concrete" : "bunker_concrete"));
                        } else {
                            set(r, u, f, Blocks.AIR.defaultBlockState());
                        }
                    }
                }
            }
        }

        /** A prop with its back against the wall, looking toward "look". */
        private void prop(int r, int u, int f, String name, Direction look) {
            set(r, u, f, mod(name).setValue(PropBlock.FACING, look));
        }

        private void stain(int r, int u, int f, String name, Direction look) {
            set(r, u, f, mod(name).setValue(BloodBlock.FACING, look));
        }

        void furnish() {
            // 3x3 entrance door
            for (int c = 0; c < 3; c++) {
                for (int row = 0; row < 3; row++) {
                    set(3 + c, 1 + row, 0, mod("bunker_door_3x3").setValue(BunkerDoorBlock.FACING, back)
                            .setValue(BunkerDoorBlock.COL, c).setValue(BunkerDoorBlock.ROW, row));
                }
            }

            // the cell: a wall of bars with a two-high door
            for (int r = 1; r <= 7; r++) {
                for (int u = 1; u <= 4; u++) {
                    String name = r == 4 && u <= 2 ? "cell_door" : "cell_bars";
                    set(r, u, 9, mod(name).setValue(CellBlock.FACING, back));
                }
            }

            // warning above the entrance, outside
            if (level.getBlockState(at(4, 4, -1)).isAir()) {
                prop(4, 4, -1, "killer_sign", back);
            }

            // ceiling lamps
            set(4, 5, 3, mod("flickering_lamp"));
            set(4, 5, 7, mod("broken_lamp"));
            set(4, 5, 12, mod("flickering_lamp"));

            // corridor
            prop(1, 1, 2, "rusty_locker", right);
            prop(1, 1, 3, "rusty_locker", right);
            prop(7, 1, 3, "old_telephone", right.getOpposite());
            prop(7, 1, 5, "broken_radio", right.getOpposite());
            prop(1, 4, 5, "dripping_pipe", right);
            prop(1, 2, 7, "whispering_grate", right);
            prop(7, 2, 7, "warning_dont_open", right.getOpposite());
            prop(2, 1, 6, "steam_vent", back);
            prop(6, 4, 6, "meat_hook", back);
            for (int f = 2; f <= 8; f++) prop(4, 1, f, "drag_marks", back);
            stain(3, 1, 8, "blood_splatter", Direction.UP);
            stain(1, 2, 4, "bloody_handprint", right);

            // inside the cell
            prop(4, 1, 10, "drag_marks", back);
            prop(2, 2, 13, "tally_marks", back);
            prop(3, 2, 13, "tally_marks", back);
            prop(5, 3, 13, "watching_eyes", back);
            prop(6, 2, 13, "warning_hears_you", back);
            prop(1, 1, 13, "bone_pile", back);
            prop(7, 1, 12, "rusty_cage", right.getOpposite());
            prop(2, 4, 11, "meat_hook", back);
            stain(4, 1, 12, "blood_splatter", Direction.UP);
            stain(1, 2, 11, "bloody_handprint", right);
            stain(7, 2, 10, "bloody_handprint", right.getOpposite());
        }
    }
}
