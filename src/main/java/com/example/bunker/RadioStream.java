package com.example.bunker;

import org.watermedia.api.player.MRL;
import org.watermedia.api.player.MediaPlayer;
import org.watermedia.api.player.PlayerAPI;

import java.net.URI;

/** Audio-only WaterMedia player for one radio. Never loaded when WaterMedia is missing. */
public class RadioStream {
    private final MRL mrl;
    private MediaPlayer player;

    public RadioStream(String url) {
        mrl = PlayerAPI.mrl(URI.create(url.trim()));
    }

    public void tick(int volume) {
        if (player == null) {
            if (!mrl.status().loaded()) return;
            player = PlayerAPI.player(mrl, () -> PlayerAPI.headlessEngine(), () -> PlayerAPI.alEngine());
            if (player == null) return;
            player.start();
        }
        player.volume(volume);
    }

    public String status() {
        MRL.Status state = mrl.status();
        if (state.failed() || String.valueOf(state).equals("BLOCKED")) return "NO SIGNAL";
        if (!state.loaded() || player == null) return "TUNING";
        if (player.error()) return "NO SIGNAL";
        return String.valueOf(player.status()).equals("PLAYING") ? "ON AIR" : "TUNING";
    }

    public void release() {
        if (player != null) {
            player.release();
            player = null;
        }
    }
}
