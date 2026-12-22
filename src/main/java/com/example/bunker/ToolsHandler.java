package com.example.bunker;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Makes the flashlights light up what you point at (with a draining battery) and the Geiger counter click near radiation. */
public final class ToolsHandler {
    private static final Map<UUID, List<BlockPos>> LIGHTS = new HashMap<>();

    private ToolsHandler() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(ToolsHandler::tick);
    }

    private static String held(ServerPlayer player, String... names) {
        for (ItemStack stack : new ItemStack[] {player.getMainHandItem(), player.getOffhandItem()}) {
            if (stack.isEmpty()) continue;
            String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            for (String n : names) if (n.equals(path)) return path;
        }
        return null;
    }

    private static ItemStack stackOf(ServerPlayer player, String name) {
        for (ItemStack stack : new ItemStack[] {player.getMainHandItem(), player.getOffhandItem()}) {
            if (!stack.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().equals(name)) return stack;
        }
        return ItemStack.EMPTY;
    }

    private static void clear(ServerLevel level, List<BlockPos> lights) {
        for (BlockPos p : lights) if (level.getBlockState(p).is(Blocks.LIGHT)) level.removeBlock(p, false);
        lights.clear();
    }

    private static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        List<UUID> online = new ArrayList<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            online.add(player.getUUID());
            if (!(player.level() instanceof ServerLevel level)) continue;
            List<BlockPos> lights = LIGHTS.computeIfAbsent(player.getUUID(), k -> new ArrayList<>());
            String light = player.isShiftKeyDown() ? null : held(player, "flashlight", "heavy_flashlight");
            ItemStack stack = light == null ? ItemStack.EMPTY : stackOf(player, light);
            boolean heavy = "heavy_flashlight".equals(light);
            boolean dead = !stack.isEmpty() && stack.getDamageValue() >= stack.getMaxDamage() - 1;
            if (light == null || dead) {
                if (!lights.isEmpty()) clear(level, lights);
            } else {
                if (now % 20 == 0 && !player.isCreative()) stack.setDamageValue(Math.min(stack.getMaxDamage() - 1, stack.getDamageValue() + 1));
                boolean weak = stack.getDamageValue() > stack.getMaxDamage() * 0.85 && level.getRandom().nextInt(4) == 0;
                if (now % 2 == 0) {
                    clear(level, lights);
                    if (!weak) beam(level, player, lights, heavy);
                }
            }
            if (now % 4 == 0 && held(player, "geiger_counter") != null) geiger(level, player);
        }
        LIGHTS.keySet().removeIf(id -> {
            if (online.contains(id)) return false;
            server.getAllLevels().forEach(l -> clear(l, LIGHTS.get(id)));
            return true;
        });
    }

    private static void beam(ServerLevel level, ServerPlayer player, List<BlockPos> lights, boolean heavy) {
        double range = heavy ? 24 : 14;
        HitResult hit = player.pick(range, 1.0F, false);
        Vec3 eye = player.getEyePosition();
        Vec3 end = hit.getLocation();
        double length = end.distanceTo(eye);
        BlockPos tip = hit instanceof BlockHitResult block ? block.getBlockPos().relative(block.getDirection()) : BlockPos.containing(end);
        put(level, tip, heavy ? 15 : 13, lights);
        if (length > 6) put(level, BlockPos.containing(eye.lerp(end, 0.55)), 9, lights);
        if (length > 3) put(level, BlockPos.containing(eye.lerp(end, 0.25)), 6, lights);
    }

    private static void put(ServerLevel level, BlockPos p, int lightLevel, List<BlockPos> lights) {
        if (!level.getBlockState(p).isAir()) return;
        level.setBlock(p, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, lightLevel), Block.UPDATE_CLIENTS);
        lights.add(p.immutable());
    }

    private static void geiger(ServerLevel level, ServerPlayer player) {
        double best = 99;
        BlockPos center = player.blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-12, -6, -12), center.offset(12, 6, 12))) {
            BlockState state = level.getBlockState(p);
            if (state.isAir()) continue;
            String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
            if (path.equals("radioactive_barrel") || path.equals("radiation_warning") || path.equals("generator_core") || path.equals("biohazard_crate")) {
                best = Math.min(best, Math.sqrt(center.distSqr(p)));
            }
        }
        double chance = best > 12 ? 0.03 : 0.15 + (12 - best) / 12.0 * 0.85;
        int clicks = level.getRandom().nextDouble() < chance ? 1 + (best < 4 ? 1 : 0) : 0;
        for (int i = 0; i < clicks; i++) {
            level.playSound(null, player.blockPosition(), SoundEvents.COMPARATOR_CLICK, SoundSource.PLAYERS, 0.5F, 1.8F + level.getRandom().nextFloat() * 0.5F);
        }
    }
}
