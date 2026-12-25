package com.example.bunker;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;

/** A radio or TV that speakers can be wired to. */
public interface SpeakerHost {
    int MAX_SPEAKERS = 8;

    BlockEntity entity();

    List<BlockPos> speakers();

    void addSpeaker(BlockPos pos);

    boolean removeSpeaker(BlockPos pos);

    void clearSpeakers();

    void pruneSpeakers();

    /** Distance from the player to the closest of the host itself and its live wired speakers. */
    default double audioDistance(net.minecraft.world.entity.player.Player player, net.minecraft.world.level.Level level) {
        BlockPos at = player.blockPosition();
        double best = Math.sqrt(at.distSqr(entity().getBlockPos()));
        for (BlockPos speaker : speakers()) {
            if (level.getBlockState(speaker).getBlock() instanceof SpeakerBlock) {
                best = Math.min(best, Math.sqrt(at.distSqr(speaker)));
            }
        }
        return best;
    }
}
