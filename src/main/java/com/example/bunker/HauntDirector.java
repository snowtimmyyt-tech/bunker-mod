package com.example.bunker;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Runs random scares for players who are inside a bunker (near enough of this mod's blocks): footsteps behind you,
 * knocking, whispers, blackouts, blood writing that was not there a minute ago, and a shadow at the end of the corridor.
 * Also drives the heartbeat when a stalker or test subject is close. /haunt on|off|now controls it.
 */
public final class HauntDirector {
    private static boolean enabled = true;
    private static Set<Block> ownBlocks;
    private static final Map<UUID, Long> NEXT = new HashMap<>();
    private static final List<Task> TASKS = new ArrayList<>();
    private static final List<Temp> TEMPS = new ArrayList<>();

    private record Task(long at, Runnable action) {
    }

    private record Temp(ServerLevel level, BlockPos pos, Block block, long expire) {
    }

    private static final String[] WALL_DECALS = {"writing_help", "writing_run", "writing_behind_you", "writing_get_out", "writing_no",
            "writing_leave", "writing_dont_look", "writing_he_sees", "bloody_claw_marks", "smeared_handprints", "blood_drips",
            "blood_drips_long", "blood_spray", "arterial_spray", "blood_smear_wall", "child_drawing_family", "scratched_tally"};
    private static final String[] FLOOR_DECALS = {"blood_pool", "bloody_boot_prints", "bloody_bare_footprints", "blood_trail", "blood_drag_smear"};

    private HauntDirector() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(HauntDirector::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            TASKS.clear();
            TEMPS.clear();
            NEXT.clear();
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, access, environment) -> dispatcher.register(
                Commands.literal("haunt")
                        .then(Commands.literal("on").executes(c -> toggle(c, true)))
                        .then(Commands.literal("off").executes(c -> toggle(c, false)))
                        .then(Commands.literal("now").executes(HauntDirector::now))));
    }

    private static int toggle(CommandContext<CommandSourceStack> context, boolean on) {
        enabled = on;
        context.getSource().sendSuccess(() -> Component.literal(on ? "The bunker is awake" : "The bunker is quiet"), false);
        return 1;
    }

    private static int now(CommandContext<CommandSourceStack> context) {
        if (context.getSource().getEntity() instanceof ServerPlayer player) {
            fireRandom(player);
            return 1;
        }
        return 0;
    }

    private static Set<Block> own() {
        if (ownBlocks == null) {
            ownBlocks = new HashSet<>();
            for (Identifier id : BuiltInRegistries.BLOCK.keySet()) {
                if (id.getNamespace().equals("bunker")) BuiltInRegistries.BLOCK.getOptional(id).ifPresent(ownBlocks::add);
            }
        }
        return ownBlocks;
    }

    private static Block block(String name) {
        return BuiltInRegistries.BLOCK.getOptional(Identifier.fromNamespaceAndPath("bunker", name)).orElse(Blocks.AIR);
    }

    private static boolean inBunker(ServerLevel level, BlockPos center) {
        int count = 0;
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-6, -3, -6), center.offset(6, 3, 6))) {
            if (own().contains(level.getBlockState(p).getBlock()) && ++count >= 14) return true;
        }
        return false;
    }

    private static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        Iterator<Task> tasks = TASKS.iterator();
        while (tasks.hasNext()) {
            Task task = tasks.next();
            if (task.at() <= now) {
                tasks.remove();
                task.action().run();
            }
        }
        Iterator<Temp> temps = TEMPS.iterator();
        while (temps.hasNext()) {
            Temp temp = temps.next();
            boolean gone = !temp.level().getBlockState(temp.pos()).is(temp.block());
            if (gone || temp.expire() <= now || temp.level().getNearestPlayer(temp.pos().getX(), temp.pos().getY(), temp.pos().getZ(), 4.5, false) != null) {
                if (!gone) temp.level().removeBlock(temp.pos(), false);
                temps.remove();
            }
        }
        if (now % 20 != 0 || !enabled) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!(player.level() instanceof ServerLevel level) || player.isSpectator()) continue;
            if (!inBunker(level, player.blockPosition())) {
                NEXT.merge(player.getUUID(), (long) now + 300, Math::max);
                continue;
            }
            heartbeat(level, player);
            long next = NEXT.getOrDefault(player.getUUID(), 0L);
            if (next == 0L) NEXT.put(player.getUUID(), (long) now + 400);
            else if (now >= next) {
                fireRandom(player);
                NEXT.put(player.getUUID(), (long) now + 600 + level.getRandom().nextInt(1500));
            }
        }
    }

    /** Heart gets faster the closer a stalker or test subject is. */
    private static void heartbeat(ServerLevel level, ServerPlayer player) {
        double best = 99;
        for (BlockPos p : BlockPos.betweenClosed(player.blockPosition().offset(-8, -3, -8), player.blockPosition().offset(8, 3, 8))) {
            Block b = level.getBlockState(p).getBlock();
            if (b instanceof SubjectBlock || (b instanceof PropBlock && b.getDescriptionId().contains("mannequin"))) {
                best = Math.min(best, Math.sqrt(player.blockPosition().distSqr(p)));
            }
        }
        if (best < 8 && level.getRandom().nextDouble() < (9 - best) / 9.0) {
            level.playSound(null, player.blockPosition(), BunkerSounds.HEARTBEAT, SoundSource.AMBIENT, 0.5F + (float) (8 - best) / 10F, 1.0F + (float) (8 - best) / 20F);
        }
    }

    static void fireRandom(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) return;
        RandomSource random = level.getRandom();
        switch (random.nextInt(11)) {
            case 0, 1 -> footsteps(level, player, 0);
            case 2 -> knocking(level, player);
            case 3 -> sound(level, player, BunkerSounds.WHISPER, 1.5, 0.8F, 0.7F + random.nextFloat() * 0.3F);
            case 4 -> {
                player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0, false, false));
                level.playSound(null, player.blockPosition(), BunkerSounds.HEARTBEAT, SoundSource.AMBIENT, 1.0F, 1.0F);
            }
            case 5 -> {
                FlickerLampBlock.blackout(level, player.blockPosition(), level.getGameTime() + 100 + random.nextInt(100));
                footsteps(level, player, 30);
            }
            case 6, 7 -> bloodWriting(level, player);
            case 8 -> apparition(level, player);
            case 9 -> sound(level, player, random.nextBoolean() ? BunkerSounds.INTERCOM : BunkerSounds.DRONE, 5, 0.9F, 1.0F);
            default -> sound(level, player, random.nextBoolean() ? BunkerSounds.BREATH : BunkerSounds.CREAK_OPEN, 1.2, 0.7F, 0.8F);
        }
    }

    private static void later(MinecraftServer server, int delay, Runnable action) {
        TASKS.add(new Task(server.getTickCount() + delay, action));
    }

    private static Vec3 behind(ServerPlayer player, double distance) {
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        flat = flat.lengthSqr() < 1e-4 ? new Vec3(0, 0, 1) : flat.normalize();
        return player.position().add(flat.scale(-distance));
    }

    private static void sound(ServerLevel level, ServerPlayer player, SoundEvent event, double distance, float volume, float pitch) {
        Vec3 at = behind(player, distance);
        level.playSound(null, at.x, at.y + 1, at.z, event, SoundSource.AMBIENT, volume, pitch);
    }

    private static void footsteps(ServerLevel level, ServerPlayer player, int delay) {
        for (int i = 0; i < 7; i++) {
            double distance = 7 - i * 0.8;
            later(level.getServer(), delay + i * 8, () -> {
                Vec3 at = behind(player, distance);
                level.playSound(null, at.x, at.y, at.z, SoundType.STONE.getStepSound(), SoundSource.AMBIENT, 0.9F, 0.7F + level.getRandom().nextFloat() * 0.2F);
            });
        }
    }

    private static void knocking(ServerLevel level, ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        Vec3 side = new Vec3(-look.z, 0, look.x);
        side = side.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : side.normalize().scale(level.getRandom().nextBoolean() ? 5 : -5);
        Vec3 at = player.position().add(side);
        for (int delay : new int[] {0, 9, 21}) {
            later(level.getServer(), delay, () -> level.playSound(null, at.x, at.y + 1, at.z, SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, SoundSource.AMBIENT, 0.7F, 0.6F));
        }
    }

    private static boolean outOfView(ServerPlayer player, BlockPos p) {
        Vec3 to = Vec3.atCenterOf(p).subtract(player.getEyePosition()).normalize();
        return to.dot(player.getLookAngle()) < 0.1;
    }

    private static void bloodWriting(ServerLevel level, ServerPlayer player) {
        RandomSource random = level.getRandom();
        boolean floor = random.nextInt(4) == 0;
        Block decal = block(floor ? FLOOR_DECALS[random.nextInt(FLOOR_DECALS.length)] : WALL_DECALS[random.nextInt(WALL_DECALS.length)]);
        if (decal == Blocks.AIR) return;
        for (int attempt = 0; attempt < 40; attempt++) {
            BlockPos p = player.blockPosition().offset(random.nextInt(19) - 9, random.nextInt(4) - 1, random.nextInt(19) - 9);
            if (!level.getBlockState(p).isAir() || !outOfView(player, p) || p.distSqr(player.blockPosition()) < 9) continue;
            Direction face = null;
            if (floor) {
                if (level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)) face = Direction.UP;
            } else {
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockPos wall = p.relative(d.getOpposite());
                    if (level.getBlockState(wall).isFaceSturdy(level, wall, d)) {
                        face = d;
                        break;
                    }
                }
            }
            if (face == null) continue;
            level.setBlock(p, decal.defaultBlockState().setValue(BloodBlock.FACING, face), Block.UPDATE_ALL);
            level.playSound(null, p, SoundEvents.SLIME_BLOCK_STEP, SoundSource.AMBIENT, 0.4F, 0.6F);
            return;
        }
    }

    private static void apparition(ServerLevel level, ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(18));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK || hit.getDirection().getAxis().isVertical()) return;
        if (hit.getLocation().distanceTo(eye) < 7) return;
        BlockPos p = hit.getBlockPos().relative(hit.getDirection());
        Block figure = block("shadow_figure");
        if (figure == Blocks.AIR || !level.getBlockState(p).isAir()) return;
        level.setBlock(p, figure.defaultBlockState().setValue(BloodBlock.FACING, hit.getDirection()), Block.UPDATE_ALL);
        TEMPS.add(new Temp(level, p, figure, level.getServer().getTickCount() + 90 + level.getRandom().nextInt(60)));
        level.playSound(null, player.blockPosition(), BunkerSounds.DRONE, SoundSource.AMBIENT, 0.4F, 1.0F);
    }
}
