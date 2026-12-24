package com.example.bunker;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;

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
        ClientTickEvents.END_CLIENT_TICK.register(RadioPlayers::tick);
        ClientTickEvents.END_CLIENT_TICK.register(WireView::tick);
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.isClientSide() && world.getBlockState(hit.getBlockPos()).getBlock() instanceof RadioBlock
                    && world.getBlockState(hit.getBlockPos()).getValue(RadioBlock.ON)
                    && world.getBlockEntity(hit.getBlockPos()) instanceof RadioBlockEntity radio) {
                Minecraft.getInstance().gui.setScreen(new RadioScreen(hit.getBlockPos(), radio.url(), ((RadioBlock) world.getBlockState(hit.getBlockPos()).getBlock()).modern));
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });

        // The first click powers on through the block's normal server interaction.
        // Clicking an already-powered TV opens this client-only control panel.
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.isClientSide() && world.getBlockState(hit.getBlockPos()).getBlock() instanceof TvBlock
                    && world.getBlockState(hit.getBlockPos()).getValue(TvBlock.ON)
                    && world.getBlockEntity(hit.getBlockPos()) instanceof TvBlockEntity tv) {
                Minecraft.getInstance().gui.setScreen(new TvScreen(hit.getBlockPos(), tv.mediaType(), tv.url(),
                        net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(world.getBlockState(hit.getBlockPos()).getBlock()).getPath().startsWith("modern_")));
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });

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
