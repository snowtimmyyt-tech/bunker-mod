package com.example.bunker;

import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** CRT output pipeline: video or picture feed, scanlines, rolling sync, flicker and signal noise. */
public final class TvScreens {
    private static final int WIDTH = 128;
    private static final int HEIGHT = 96;
    private static final Map<BlockPos, Screen> SCREENS = new HashMap<>();
    private static final boolean HAS_WATERMEDIA = FabricLoader.getInstance().isModLoaded("watermedia");
    private static final Random RANDOM = new Random();
    private static final ExecutorService IMAGE_LOADER = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "Bunker-TV-image-loader");
        thread.setDaemon(true);
        return thread;
    });
    private static Object lastLevel;
    private static int counter;

    private static final class Screen {
        final Identifier id;
        final DynamicTexture texture;
        volatile String url = "";
        volatile String mediaType = "youtube";
        volatile int[] stillImage;
        volatile String loadedImageUrl = "";
        TvVideo video;
        int ticks;

        Screen(BlockPos pos) {
            id = Identifier.fromNamespaceAndPath("bunker", "tv/" + (counter++));
            texture = new DynamicTexture("bunker tv", WIDTH, HEIGHT, true);
            Minecraft.getInstance().getTextureManager().register(id, texture);
        }

        void close() {
            stopVideo();
            Minecraft.getInstance().getTextureManager().release(id);
        }

        void stopVideo() {
            if (video != null) {
                video.release();
                video = null;
            }
        }
    }

    public static Identifier texture(TvBlockEntity tv) {
        Screen screen = SCREENS.get(tv.getBlockPos());
        if (screen == null) {
            screen = new Screen(tv.getBlockPos());
            SCREENS.put(tv.getBlockPos().immutable(), screen);
            draw(screen);
        }
        return screen.id;
    }

    public static void tick(Minecraft client) {
        if (client.level != lastLevel) {
            SCREENS.values().forEach(Screen::close);
            SCREENS.clear();
            lastLevel = client.level;
        }
        if (client.level == null || client.player == null || client.isPaused()) return;

        Iterator<Map.Entry<BlockPos, Screen>> all = SCREENS.entrySet().iterator();
        while (all.hasNext()) {
            Map.Entry<BlockPos, Screen> entry = all.next();
            BlockPos pos = entry.getKey();
            Screen screen = entry.getValue();
            BlockState state = client.level.getBlockState(pos);
            double distance = Math.sqrt(client.player.blockPosition().distSqr(pos));
            if (!(state.getBlock() instanceof TvBlock) || !state.getValue(TvBlock.ON) || distance > 24
                    || !(client.level.getBlockEntity(pos) instanceof TvBlockEntity tv)) {
                screen.close();
                all.remove();
                continue;
            }
            if (!tv.url().equals(screen.url) || !tv.mediaType().equals(screen.mediaType)) {
                screen.stopVideo();
                screen.url = tv.url();
                screen.mediaType = tv.mediaType();
                screen.stillImage = null;
                screen.loadedImageUrl = "";
                if (!screen.url.isEmpty() && screen.mediaType.equals("picture")) {
                    loadPicture(screen, screen.url);
                } else if (HAS_WATERMEDIA && !screen.url.isEmpty()) {
                    try {
                        screen.video = new TvVideo(normalizeMediaUrl(screen.url));
                    } catch (RuntimeException invalidUrl) {
                        screen.stopVideo(); // Invalid URLs leave static on screen; never crash the client tick.
                    }
                }
            }
            if (screen.video != null) screen.video.tick((int) Math.max(0, 100 - distance * 7));
            boolean picture = draw(screen);
            if (!picture && screen.ticks % 38 == 0) {
                client.level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        BunkerSounds.STATIC, SoundSource.BLOCKS, 0.35F, 1.0F, false);
            }
            screen.ticks++;
        }
    }

    private static String normalizeMediaUrl(String raw) {
        String value = raw == null ? "" : raw.trim();
        java.net.URI uri = java.net.URI.create(value);
        String scheme = uri.getScheme();
        if (!"https".equalsIgnoreCase(scheme) && !"http".equalsIgnoreCase(scheme)) throw new IllegalArgumentException("Only HTTP(S) URLs are supported");
        String host = uri.getHost();
        if (host == null) throw new IllegalArgumentException("Invalid media URL");
        String lowerHost = host.toLowerCase(java.util.Locale.ROOT);
        String path = uri.getPath() == null ? "" : uri.getPath();
        if (lowerHost.equals("youtu.be")) {
            String id = path.replaceFirst("^/", "").split("/")[0];
            if (id.isBlank()) throw new IllegalArgumentException("Missing YouTube video ID");
            return "https://www.youtube.com/watch?v=" + id;
        }
        if (lowerHost.equals("youtube.com") || lowerHost.equals("www.youtube.com") || lowerHost.equals("m.youtube.com") || lowerHost.equals("music.youtube.com")) {
            if (path.startsWith("/shorts/") || path.startsWith("/embed/") || path.startsWith("/live/")) {
                String id = path.substring(path.lastIndexOf('/') + 1).split("[?&]")[0];
                if (id.isBlank()) throw new IllegalArgumentException("Missing YouTube video ID");
                return "https://www.youtube.com/watch?v=" + id;
            }
            if (path.equals("/watch") && uri.getRawQuery() != null && java.util.Arrays.stream(uri.getRawQuery().split("&")).anyMatch(q -> q.startsWith("v="))) return "https://www.youtube.com/watch?" + uri.getRawQuery();
        }
        return uri.toASCIIString();
    }
    private static void loadPicture(Screen screen, String url) {
        IMAGE_LOADER.execute(() -> {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(url).openConnection();
                connection.setConnectTimeout(8000);
                connection.setReadTimeout(12000);
                connection.setInstanceFollowRedirects(true);
                connection.setRequestProperty("User-Agent", "BunkerMod-OldTV/1.8");
                try (InputStream stream = connection.getInputStream()) {
                    BufferedImage source = ImageIO.read(stream);
                    if (source == null || source.getWidth() > 8192 || source.getHeight() > 8192) return;
                    int[] pixels = new int[WIDTH * HEIGHT];
                    for (int y = 0; y < HEIGHT; y++) {
                        int sy = y * source.getHeight() / HEIGHT;
                        for (int x = 0; x < WIDTH; x++) {
                            int sx = x * source.getWidth() / WIDTH;
                            pixels[y * WIDTH + x] = source.getRGB(sx, sy);
                        }
                    }
                    if (url.equals(screen.url) && screen.mediaType.equals("picture")) {
                        screen.stillImage = pixels;
                        screen.loadedImageUrl = url;
                    }
                }
            } catch (Exception ignored) {
                // A bad or unreachable image URL leaves the TV showing live static.
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    private static boolean draw(Screen screen) {
        int[] pixels = new int[WIDTH * HEIGHT];
        boolean videoFrame = screen.video != null && screen.video.frame(pixels, WIDTH, HEIGHT);
        boolean picture = videoFrame || (screen.stillImage != null && screen.url.equals(screen.loadedImageUrl));
        if (!videoFrame && picture) System.arraycopy(screen.stillImage, 0, pixels, 0, pixels.length);

        int bar = screen.ticks * 3 % (HEIGHT + 30) - 15;
        double flicker = 0.91 + RANDOM.nextDouble() * 0.09;
        if (screen.ticks % 47 == 0) flicker *= 0.72;
        NativeImage image = screen.texture.getPixels();
        for (int y = 0; y < HEIGHT; y++) {
            int bandShift = (screen.ticks % 19 < 2 && y % 11 < 3) ? RANDOM.nextInt(5) - 2 : 0;
            double scanline = y % 3 == 0 ? 0.58 : 1.0;
            double roll = Math.abs(y - bar) < 7 ? 1.24 : 1.0;
            for (int x = 0; x < WIDTH; x++) {
                int sx = Math.floorMod(x + bandShift + (y % 17 == 0 && screen.ticks % 5 == 0 ? 1 : 0), WIDTH);
                int colour = pixels[y * WIDTH + sx];
                int grain = picture ? RANDOM.nextInt(25) - 12 : 0;
                int noise = picture ? 0 : 24 + RANDOM.nextInt(210);
                int r = picture ? (colour >> 16 & 255) + grain : noise;
                int g = picture ? (colour >> 8 & 255) + grain : noise;
                int b = picture ? (colour & 255) + grain : noise;
                if (picture && RANDOM.nextInt(700) == 0) {
                    r = RANDOM.nextInt(256);
                    g = RANDOM.nextInt(256);
                    b = RANDOM.nextInt(256);
                }
                double brightness = scanline * roll * flicker;
                image.setPixel(x, y, 0xFF000000 | clamp(r * brightness) << 16
                        | clamp(g * brightness) << 8 | clamp(b * brightness));
            }
        }
        screen.texture.upload();
        return picture;
    }

    private static int clamp(double value) {
        return (int) Math.max(0, Math.min(255, value));
    }

    private TvScreens() {
    }
}
