package com.example.bunker;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public final class TvSelfTest {
    private static final String[] URLS = {
        "https://raw.githubusercontent.com/FabricMC/fabric-example-mod/HEAD/src/main/resources/assets/modid/icon.png",
        "https://www.youtube.com/watch?v=jNQXAC9IVRw",
        "https://www.twitch.tv/monstercat"
    };
    private static int ticks, index;
    private static TvVideo video;

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (++ticks < 400) return;
            try {
                int t = (ticks - 400) % 1200;
                if (t == 0) {
                    if (video != null) video.release();
                    if (index >= URLS.length) { System.out.println("TVTEST done"); client.stop(); return; }
                    System.out.println("TVTEST url " + URLS[index]);
                    video = new TvVideo(URLS[index++]);
                }
                video.tick(0);
                if (t % 100 == 99) {
                    int[] out = new int[128 * 96];
                    boolean ok = video.frame(out, 128, 96);
                    System.out.println("TVTEST frame=" + ok + " distinct=" + java.util.Arrays.stream(out).distinct().count() + " " + video.debug());
                }
            } catch (Throwable e) {
                System.out.println("TVTEST crash " + e);
                e.printStackTrace();
                client.stop();
            }
        });
    }
}
