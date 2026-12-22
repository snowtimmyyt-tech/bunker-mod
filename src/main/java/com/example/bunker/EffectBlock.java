package com.example.bunker;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** A facility block that throws particles or sounds while someone is nearby. NONE is just a plain block. */
public class EffectBlock extends Block {
    public enum Kind { NONE, ALARM, VENT, GENERATOR, COOLANT, BARREL, SHOWER, RELAY, SPARK, BUBBLE, FURNACE, CRIMSON }

    private final Kind kind;

    public EffectBlock(Kind kind, Properties props) {
        super(props);
        this.kind = kind;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + random.nextDouble(), y = pos.getY() + 1.05, z = pos.getZ() + random.nextDouble();
        switch (kind) {
            case BARREL -> {
                if (random.nextInt(3) == 0) level.addParticle(ParticleTypes.HAPPY_VILLAGER, x, y, z, 0, 0.02, 0);
            }
            case COOLANT -> {
                if (random.nextInt(4) == 0) level.addParticle(ParticleTypes.CLOUD, x, y, z, 0, 0.03, 0);
            }
            case VENT -> {
                if (random.nextInt(2) == 0) level.addParticle(ParticleTypes.CLOUD, x, y, z, 0, 0.06, 0);
            }
            case GENERATOR -> {
                if (random.nextInt(6) == 0) {
                    level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, y - 0.4, z, random.nextDouble() - 0.5, 0.2, random.nextDouble() - 0.5);
                    level.playLocalSound(x, y, z, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.12F, 1.8F, false);
                }
            }
            case SHOWER -> {
                level.addParticle(ParticleTypes.DRIPPING_DRIPSTONE_WATER, pos.getX() + 0.5, pos.getY() - 0.05, pos.getZ() + 0.5, 0, 0, 0);
            }
            case SPARK -> {
                if (random.nextInt(9) == 0) {
                    level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, y - 0.5, z, random.nextDouble() - 0.5, 0.1, random.nextDouble() - 0.5);
                    level.playLocalSound(x, y, z, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.1F, 2.0F, false);
                }
            }
            case BUBBLE -> {
                if (random.nextInt(3) == 0) level.addParticle(ParticleTypes.BUBBLE, x, y, z, 0, 0.04, 0);
            }
            case FURNACE -> {
                if (random.nextInt(4) == 0) {
                    level.addParticle(ParticleTypes.SMOKE, x, y, z, 0, 0.04, 0);
                    level.addParticle(ParticleTypes.FLAME, x, y - 0.3, z, 0, 0.01, 0);
                }
            }
            case CRIMSON -> {
                if (random.nextInt(5) == 0) level.addParticle(ParticleTypes.CRIMSON_SPORE, x, y, z, 0, 0.01, 0);
            }
            case RELAY -> {
                if (random.nextInt(8) == 0) level.addParticle(ParticleTypes.END_ROD, x, y, z, 0, 0.05, 0);
            }
            case ALARM -> {
                if (random.nextInt(20) == 0) level.playLocalSound(x, y, z, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 0.2F, 1.9F, false);
            }
            default -> {
            }
        }
    }
}
