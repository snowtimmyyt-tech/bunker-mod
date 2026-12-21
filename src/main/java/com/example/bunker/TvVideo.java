package com.example.bunker;

import org.watermedia.api.player.AWTEngine;
import org.watermedia.api.player.MRL;
import org.watermedia.api.player.MediaPlayer;
import org.watermedia.api.player.PlayerAPI;

import java.awt.image.BufferedImage;
import java.net.URI;
import java.util.Arrays;
import java.util.Locale;

/** The only class that touches WaterMedia. It is never loaded when WaterMedia is missing. */
public class TvVideo {
    private final MRL mrl;
    private MediaPlayer player;
    private AWTEngine screen;
    private volatile boolean frameReady;

    public TvVideo(String url) {
        mrl = PlayerAPI.mrl(URI.create(url.trim()));
    }

    public void tick(int volume) {
        if (player == null) {
            if (!mrl.status().loaded()) return;   // still looking up the link, or it failed
            AWTEngine engine = PlayerAPI.awtEngine(() -> frameReady = true);
            screen = engine;
            player = PlayerAPI.player(mrl, () -> engine, () -> PlayerAPI.alEngine());
            if (player == null) return;
            player.repeat(true);
            player.start();
        }
        player.volume(volume);
    }

    /** Short text for the TV to show while there is no picture, or an empty string when all is well. */
    public String status() {
        MRL.Status state = mrl.status();
        if (state.failed() || String.valueOf(state).equals("BLOCKED")) return classify(mrl.exception(), String.valueOf(state));
        if (!state.loaded() || player == null) return "LOADING";
        if (player.error()) return classify(player.exception(), "ERROR");
        return frameReady ? "" : "LOADING";
    }

    private static String classify(Throwable error, String state) {
        StringBuilder text = new StringBuilder();
        int depth = 0;
        for (Throwable t = error; t != null && depth++ < 8; t = t.getCause()) text.append(t.getMessage()).append(' ');
        String m = text.toString().toLowerCase(Locale.ROOT);
        if (m.contains("not a bot") || m.contains("sign in") || m.contains("po_token") || m.contains("cookies")) return "YT BLOCKED";
        if (m.contains("offline")) return "OFFLINE";
        if (m.contains("private") || m.contains("unavailable") || m.contains("not available")) return "UNAVAILABLE";
        if (state.equals("BLOCKED") || m.contains("blacklist") || m.contains("whitelist")) return "SITE BLOCKED";
        return "NO SIGNAL";
    }

    /** Copies the current frame into out, keeping its shape with black bars. Returns false while there is no picture. */
    public boolean frame(int[] out, int width, int height) {
        if (!frameReady || screen == null) return false;
        BufferedImage image = screen.image();
        if (image == null) return false;
        int w = image.getWidth(), h = image.getHeight();
        if (w <= 0 || h <= 0) return false;
        double fit = Math.min((double) width / w, (double) height / h);
        int dw = Math.max(1, (int) (w * fit)), dh = Math.max(1, (int) (h * fit));
        int ox = (width - dw) / 2, oy = (height - dh) / 2;
        Arrays.fill(out, 0xFF000000);
        for (int y = 0; y < dh; y++) {
            int sy = Math.min(h - 1, y * h / dh);
            for (int x = 0; x < dw; x++) {
                out[(oy + y) * width + ox + x] = image.getRGB(Math.min(w - 1, x * w / dw), sy) | 0xFF000000;
            }
        }
        return true;
    }

    public void release() {
        frameReady = false;
        if (player != null) {
            player.release();
            player = null;
        }
        screen = null;
    }
}
