package com.example.bunker;

import org.watermedia.api.player.HeadlessGFXEngine;
import org.watermedia.api.player.MRL;
import org.watermedia.api.player.MediaPlayer;
import org.watermedia.api.player.PlayerAPI;
import org.watermedia.api.util.PixelFormat;

import java.net.URI;
import java.nio.ByteBuffer;

/** The only class that touches WaterMedia. It is never loaded when WaterMedia is missing. */
public class TvVideo {
    private final MRL mrl;
    private MediaPlayer player;
    private HeadlessGFXEngine screen;

    public TvVideo(String url) {
        mrl = PlayerAPI.mrl(URI.create(url.trim()));
    }

    public void tick(int volume) {
        if (player == null) {
            if (!mrl.status().loaded()) return;   // still looking up the link, or it failed
            screen = PlayerAPI.headlessEngine();
            HeadlessGFXEngine engine = screen;
            player = PlayerAPI.player(mrl, () -> engine, () -> PlayerAPI.alEngine());
            if (player == null) return;
            player.repeat(true);
            player.start();
        }
        player.volume(volume);
    }

    /** Copies the current frame into out. Returns false while there is no picture. */
    public boolean frame(int[] out, int width, int height) {
        if (screen == null) return false;
        ByteBuffer data = screen.lastUpload();
        PixelFormat format = screen.format();
        int w = screen.width(), h = screen.height();
        if (data == null || format == null || w <= 0 || h <= 0 || format.compressed()) return false;

        int stride = data.limit() / h;
        int wide = screen.bits() > 8 ? 2 : 1;
        int step = switch (format) {
            case RGBA, BGRA -> 4;
            case RGB -> 3;
            case YUYV, UYVY -> 2;
            default -> wide;   // planar video: the first plane is brightness, giving black and white
        };
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int at = y * h / height * stride + x * w / width * step;
                if (at + Math.max(step, wide) > data.limit()) return false;
                int argb;
                if (format == PixelFormat.RGBA || format == PixelFormat.RGB) {
                    argb = rgb(data.get(at) & 255, data.get(at + 1) & 255, data.get(at + 2) & 255);
                } else if (format == PixelFormat.BGRA) {
                    argb = rgb(data.get(at + 2) & 255, data.get(at + 1) & 255, data.get(at) & 255);
                } else {
                    int light;
                    if (format == PixelFormat.UYVY) {
                        light = data.get(at + 1) & 255;
                    } else if (wide == 2 && format != PixelFormat.YUYV) {
                        light = Math.min(255, ((data.get(at) & 255) | (data.get(at + 1) & 255) << 8) >> (screen.bits() - 8));
                    } else {
                        light = data.get(at) & 255;
                    }
                    argb = rgb(light, light, light);
                }
                out[y * width + x] = argb;
            }
        }
        return true;
    }

    private static int rgb(int r, int g, int b) {
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    public String debug() {
        String text = "mrl=" + mrl.status() + " sources=" + (mrl.status().loaded() ? mrl.sourceCount() : -1) + " mrlError=" + mrl.exception();
        if (player != null) text += " player=" + player.getClass().getSimpleName() + " status=" + player.status() + " error=" + player.exception();
        if (screen != null) text += " format=" + screen.format() + " bits=" + screen.bits() + " size=" + screen.width() + "x" + screen.height()
                + " uploads=" + screen.uploadCount() + " buffer=" + (screen.lastUpload() == null ? null : screen.lastUpload().limit());
        return text;
    }

    public void release() {
        if (player != null) {
            player.release();
            player = null;
        }
        screen = null;
    }
}
