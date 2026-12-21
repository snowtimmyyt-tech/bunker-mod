package com.example.bunker;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

/** A looping hum tied to one lamp. It cuts out the moment the lamp goes dark. */
public class HumSound extends AbstractTickableSoundInstance {
    private final BlockPos pos;

    public HumSound(BlockPos pos) {
        super(BunkerSounds.HUM, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.pos = pos;
        this.x = pos.getX() + 0.5;
        this.y = pos.getY() + 0.5;
        this.z = pos.getZ() + 0.5;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.35F;
    }

    public static boolean isHumming(BlockState state) {
        if (state.getBlock() instanceof SteadyLampBlock) return true;
        return state.getBlock() instanceof FlickerLampBlock && state.getValue(FlickerLampBlock.LIT);
    }

    public void silence() {
        stop();
    }

    @Override
    public void tick() {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null || !isHumming(client.level.getBlockState(pos))
                || client.player.blockPosition().distSqr(pos) > 144) {
            stop();
        }
    }
}
