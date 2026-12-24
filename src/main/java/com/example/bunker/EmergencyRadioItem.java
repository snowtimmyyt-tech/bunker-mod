package com.example.bunker;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Scans for a signal. What answers is rarely friendly, and sometimes the bunker answers too. */
public class EmergencyRadioItem extends Item {
    public EmergencyRadioItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) {
            var random = level.getRandom();
            var sound = switch (random.nextInt(4)) {
                case 0 -> BunkerSounds.STATIC;
                case 1 -> BunkerSounds.WHISPER;
                default -> BunkerSounds.LOGS[random.nextInt(BunkerSounds.LOGS.length)];
            };
            level.playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 1.0F, 1.0F);
            if (player instanceof ServerPlayer sp) sp.sendSystemMessage(Component.literal("...scanning... signal lost"), true);
            if (random.nextInt(4) == 0 && player instanceof ServerPlayer serverPlayer) HauntDirector.fireRandom(serverPlayer);
        }
        return InteractionResult.SUCCESS;
    }
}
