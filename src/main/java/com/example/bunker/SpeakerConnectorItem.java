package com.example.bunker;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Right-click a radio to pick it, then right-click speakers to wire them to it.
 * Sneak + right-click a speaker to cut its wire, sneak + right-click the radio to cut them all.
 * While it is held, yellow wires show every connection nearby.
 */
public class SpeakerConnectorItem extends Item {
    private static final Map<UUID, BlockPos> SELECTED = new HashMap<>();
    private static final double MAX_DISTANCE = 40.0;

    public SpeakerConnectorItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide() || !(context.getPlayer() instanceof ServerPlayer player)) return InteractionResult.SUCCESS;
        BlockPos pos = context.getClickedPos();
        boolean sneaking = player.isShiftKeyDown();
        if (level.getBlockEntity(pos) instanceof RadioBlockEntity radio) {
            if (sneaking) {
                radio.clearSpeakers();
                say(player, "All speakers disconnected");
            } else {
                SELECTED.put(player.getUUID(), pos.immutable());
                radio.pruneSpeakers();
                say(player, "Radio selected - " + radio.speakers().size() + "/" + RadioBlockEntity.MAX_SPEAKERS + " speakers wired. Now click a speaker.");
            }
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockState(pos).getBlock() instanceof SpeakerBlock) {
            BlockPos radioPos = SELECTED.get(player.getUUID());
            if (radioPos == null || !(level.getBlockEntity(radioPos) instanceof RadioBlockEntity radio)) {
                say(player, "Click a radio first");
                return InteractionResult.SUCCESS;
            }
            if (sneaking) {
                say(player, radio.removeSpeaker(pos) ? "Speaker disconnected" : "That speaker was not wired to this radio");
            } else if (radio.speakers().contains(pos)) {
                say(player, "Already connected");
            } else if (radio.speakers().size() >= RadioBlockEntity.MAX_SPEAKERS) {
                say(player, "This radio already has " + RadioBlockEntity.MAX_SPEAKERS + " speakers");
            } else if (Math.sqrt(radioPos.distSqr(pos)) > MAX_DISTANCE) {
                say(player, "Too far away - the wire only reaches " + (int) MAX_DISTANCE + " blocks");
            } else {
                radio.addSpeaker(pos);
                say(player, "Speaker connected (" + radio.speakers().size() + "/" + RadioBlockEntity.MAX_SPEAKERS + ")");
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    private static void say(ServerPlayer player, String text) {
        player.sendSystemMessage(Component.literal(text), true);
    }
}
