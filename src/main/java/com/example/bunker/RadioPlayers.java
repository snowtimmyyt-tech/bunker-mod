package com.example.bunker;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Client side: keeps one audio stream per powered radio near the player, and stops it when it is off or far away. */
public final class RadioPlayers {
    private static final boolean HAS_WATERMEDIA = FabricLoader.getInstance().isModLoaded("watermedia");
    private static final int RANGE = 24;
    private static final Map<BlockPos, Entry> STREAMS = new HashMap<>();
    private static Object lastLevel;

    private static final class Entry {
        String url = "";
        RadioStream stream;
        String problem = "";
        long seen;
    }

    /** Called by each radio's client ticker. */
    public static void touch(RadioBlockEntity radio) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null) return;
        BlockPos pos = radio.getBlockPos();
        BlockState state = radio.getBlockState();
        double distance = Math.sqrt(client.player.blockPosition().distSqr(pos));
        for (BlockPos speaker : radio.speakers()) {   // wired speakers make the radio audible around them too
            if (client.level.getBlockState(speaker).getBlock() instanceof SpeakerBlock) {
                distance = Math.min(distance, Math.sqrt(client.player.blockPosition().distSqr(speaker)));
            }
        }
        if (!state.getValue(RadioBlock.ON) || radio.url().isEmpty() || distance > RANGE) return;
        Entry entry = STREAMS.computeIfAbsent(pos.immutable(), p -> new Entry());
        entry.seen = client.level.getGameTime();
        if (!radio.url().equals(entry.url)) {
            stop(entry);
            entry.url = radio.url();
            entry.problem = "";
            if (!HAS_WATERMEDIA) entry.problem = "NEED WATERMEDIA";
            else {
                try {
                    entry.stream = new RadioStream(entry.url);
                } catch (RuntimeException badUrl) {
                    entry.problem = "BAD LINK";
                }
            }
        }
        if (entry.stream != null) entry.stream.tick((int) Math.max(0, 100 - distance * 100.0 / RANGE));
    }

    public static void tick(Minecraft client) {
        if (client.level != lastLevel) {
            STREAMS.values().forEach(RadioPlayers::stop);
            STREAMS.clear();
            lastLevel = client.level;
        }
        if (client.level == null) return;
        long now = client.level.getGameTime();
        Iterator<Entry> all = STREAMS.values().iterator();
        while (all.hasNext()) {
            Entry entry = all.next();
            if (now - entry.seen > 5) {   // radio switched off, removed, or out of range
                stop(entry);
                all.remove();
            }
        }
    }

    public static String status(BlockPos pos) {
        Entry entry = STREAMS.get(pos);
        if (entry == null) return "";
        if (!entry.problem.isEmpty()) return entry.problem;
        return entry.stream == null ? "" : entry.stream.status();
    }

    private static void stop(Entry entry) {
        if (entry.stream != null) {
            entry.stream.release();
            entry.stream = null;
        }
    }
}
