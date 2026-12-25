package com.example.bunker;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Client side: while the Speaker Connector is held, draws yellow wires from each radio to its speakers. */
public final class WireView {
    private static final Map<BlockPos, Seen> RADIOS = new HashMap<>();
    private static final DustParticleOptions YELLOW = new DustParticleOptions(0xFFE020, 0.55F);

    private record Seen(SpeakerHost radio, long time) {}

    /** Called from each loaded radio's client ticker. */
    public static void register(SpeakerHost radio) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) return;
        RADIOS.put(radio.entity().getBlockPos().immutable(), new Seen(radio, client.level.getGameTime()));
    }

    static boolean holdingConnector(Player player) {
        return player.getMainHandItem().getItem() instanceof SpeakerConnectorItem
                || player.getOffhandItem().getItem() instanceof SpeakerConnectorItem;
    }

    public static void tick(Minecraft client) {
        if (client.level == null || client.player == null) {
            RADIOS.clear();
            return;
        }
        long now = client.level.getGameTime();
        Iterator<Seen> all = RADIOS.values().iterator();
        while (all.hasNext()) {
            if (now - all.next().time() > 40) all.remove();
        }
        if (now % 4 != 0 || !holdingConnector(client.player)) return;
        Vec3 eye = client.player.position();
        for (Seen seen : RADIOS.values()) {
            SpeakerHost radio = seen.radio();
            if (radio.entity().isRemoved() || eye.distanceToSqr(Vec3.atCenterOf(radio.entity().getBlockPos())) > 48 * 48) continue;
            Vec3 from = Vec3.atCenterOf(radio.entity().getBlockPos()).add(0, 0.35, 0);
            for (BlockPos speaker : radio.speakers()) {
                if (!(client.level.getBlockState(speaker).getBlock() instanceof SpeakerBlock)) continue;
                Vec3 to = Vec3.atCenterOf(speaker);
                double length = from.distanceTo(to);
                int steps = Math.max(2, (int) (length * 3));
                for (int i = 0; i <= steps; i++) {
                    double t = i / (double) steps;
                    double sag = Math.sin(t * Math.PI) * Math.min(0.5, length * 0.08);
                    client.level.addParticle(YELLOW, from.x + (to.x - from.x) * t, from.y + (to.y - from.y) * t - sag,
                            from.z + (to.z - from.z) * t, 0, 0, 0);
                }
            }
        }
    }
}
