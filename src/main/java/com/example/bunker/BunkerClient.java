package com.example.bunker;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BunkerClient implements ClientModInitializer {
    private static final int MAX_HUMS = 6;   // more would use up the game's sound channels
    private final Map<BlockPos, HumSound> hums = new HashMap<>();
    private Object lastLevel;

    @Override
    public void onInitializeClient() {
        BlockEntityRenderers.register(BunkerMod.tvEntity, context -> new TvRenderer());
        ClientTickEvents.END_CLIENT_TICK.register(TvScreens::tick);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.level != lastLevel) {
                hums.values().forEach(HumSound::silence);
                hums.clear();
                lastLevel = client.level;
            }
            if (client.level == null || client.player == null || client.level.getGameTime() % 2 != 0) return;

            hums.values().removeIf(HumSound::isStopped);
            BlockPos me = client.player.blockPosition();
            List<BlockPos> lamps = new ArrayList<>();
            for (BlockPos p : BlockPos.betweenClosed(me.offset(-8, -6, -8), me.offset(8, 6, 8))) {
                if (HumSound.isHumming(client.level.getBlockState(p))) lamps.add(p.immutable());
            }
            lamps.sort(Comparator.comparingDouble(me::distSqr));
            for (BlockPos p : lamps) {
                if (hums.size() >= MAX_HUMS) break;
                if (!hums.containsKey(p)) {
                    HumSound hum = new HumSound(p);
                    hums.put(p, hum);
                    client.getSoundManager().play(hum);
                }
            }
        });
    }
}
