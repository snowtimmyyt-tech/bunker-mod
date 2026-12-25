package com.example.bunker;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Ceiling and wall speakers (generated list). */
final class SpeakerContent {
    private SpeakerContent() {}

    static void register() {
        speaker("ceiling_speaker_round", 1, 1, 15, 2, 15);
        speaker("ceiling_speaker_square", 1, 1, 15, 3, 15);
        speaker("ceiling_speaker_cone", 1, 1, 15, 6, 15);
        speaker("ceiling_speaker_pa", 2, 2, 14, 7, 14);
        speaker("ceiling_speaker_brass", 0, 0, 16, 5, 16);
        speaker("ceiling_speaker_bloody", 1, 1, 15, 2, 15);
        speaker("ceiling_speaker_cage", 1, 1, 15, 4, 15);
        speaker("wall_speaker_box", 3, 2, 13, 5, 14);
        speaker("wall_speaker_tower", 5, 0, 11, 4, 16);
        speaker("wall_speaker_horn", 1, 1, 15, 8, 15);
        speaker("wall_speaker_wood", 2, 1, 14, 6, 15);
        speaker("wall_speaker_intercom", 3, 2, 13, 2, 14);
        speaker("wall_speaker_rusted", 3, 2, 13, 5, 14);
        speaker("wall_speaker_bloody", 3, 2, 13, 5, 14);
        speaker("wall_speaker_bar", 0, 5, 16, 3, 11);
        speaker("wall_speaker_sub", 1, 1, 15, 8, 15);
        speaker("wall_speaker_angled", 3, 2, 13, 12, 14);
        speaker("wall_speaker_slim", 4, 1, 12, 6, 15);
    }

    private static void speaker(String name, double x1, double z1, double x2, double y2, double z2) {
        Block made = BunkerMod.block(name, p -> new SpeakerBlock(x1, z1, x2, y2, z2, p),
                BlockBehaviour.Properties.of().strength(1.0F).sound(SoundType.METAL).noOcclusion());
        BunkerMod.item(name, p -> new BlockItem(made, p), new Item.Properties().useBlockDescriptionPrefix());
    }
}
