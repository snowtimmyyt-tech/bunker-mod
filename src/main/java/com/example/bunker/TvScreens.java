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
        volatile boolean imageFailed;
        String problem = "";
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
            if (client.level.getBlockEntity(pos) instanceof TvBlockEntity wired) distance = wired.audioDistance(client.player, client.level);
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
                screen.imageFailed = false;
                screen.problem = "";
                if (!screen.url.isEmpty()) {
                    if (screen.mediaType.equals("picture")) loadPicture(screen, screen.url);
                    else if (!HAS_WATERMEDIA) screen.problem = "NEED WATERMEDIA";
                    else startVideo(screen);
                }
            }
            // pictures the plain loader cannot read (webp, gif, odd hosts) are handed to WaterMedia
            if (screen.imageFailed && screen.video == null && screen.problem.isEmpty() && !screen.url.isEmpty()) {
                if (HAS_WATERMEDIA) startVideo(screen); else screen.problem = "BAD IMAGE";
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

    private static void startVideo(Screen screen) {
        try {
            screen.video = new TvVideo(normalizeMediaUrl(screen.url));
        } catch (RuntimeException invalidUrl) {
            screen.stopVideo();
            screen.problem = "BAD LINK";   // never crash the client tick over a typo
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
            if (path.equals("/watch") && uri.getRawQuery() != null && java.util.Arrays.stream(uri.getRawQuery().split("&")).anyMatch(q -> q.startsWith("v="))) return "https://www.youtube.com/watch?" + java.util.Arrays.stream(uri.getRawQuery().split("&")).filter(q -> q.startsWith("v=")).findFirst().orElse("");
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
                    if (source == null || source.getWidth() > 8192 || source.getHeight() > 8192) {
                        screen.imageFailed = true;
                        return;
                    }
                    int[] pixels = new int[WIDTH * HEIGHT];
                    java.util.Arrays.fill(pixels, 0xFF000000);
                    double fit = Math.min((double) WIDTH / source.getWidth(), (double) HEIGHT / source.getHeight());
                    int dw = Math.max(1, (int) (source.getWidth() * fit)), dh = Math.max(1, (int) (source.getHeight() * fit));
                    int ox = (WIDTH - dw) / 2, oy = (HEIGHT - dh) / 2;
                    for (int y = 0; y < dh; y++) {
                        for (int x = 0; x < dw; x++) {
                            pixels[(oy + y) * WIDTH + ox + x] = source.getRGB(x * source.getWidth() / dw, y * source.getHeight() / dh) | 0xFF000000;
                        }
                    }
                    if (url.equals(screen.url) && screen.mediaType.equals("picture")) {
                        screen.stillImage = pixels;
                        screen.loadedImageUrl = url;
                    }
                }
            } catch (Exception ignored) {
                screen.imageFailed = true;   // WaterMedia gets the next try, otherwise the TV says BAD IMAGE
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
        if (!picture && screen.url.isEmpty() && screen.ticks % 700 > 695) drawFace(image);
        if (!picture && !screen.url.isEmpty()) {
            String text = screen.problem;
            if (text.isEmpty()) text = screen.video != null ? screen.video.status() : "LOADING";
            if (!text.isEmpty()) drawText(image, text);
        }
        screen.texture.upload();
        return picture;
    }

    /** A pale face that flashes up for a few frames in the static. */
    private static void drawFace(NativeImage image) {
        int jx = RANDOM.nextInt(5) - 2;
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                double fx = (x - 64 - jx) / 24.0, fy = (y - 48) / 33.0;
                if (fx * fx + fy * fy > 1) continue;
                int g = 150 + RANDOM.nextInt(40);
                boolean eye = Math.pow((x - 55 - jx) / 5.0, 2) + Math.pow((y - 40) / 7.0, 2) < 1 || Math.pow((x - 73 - jx) / 5.0, 2) + Math.pow((y - 40) / 7.0, 2) < 1;
                boolean mouth = x > 56 + jx && x < 72 + jx && y > 62 && y < 66 + (x % 3 == 0 ? 2 : 0);
                if (eye || mouth) g = 6;
                image.setPixel(x, y, 0xFF000000 | g << 16 | g << 8 | (g - 8));
            }
        }
    }

    private static final String GLYPHS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789 ";
    private static final String[] BITS = {
        "010101111101101", "110101110101110", "011100100100011", "110101101101110", "111100110100111", "111100110100100",
        "011100101101011", "101101111101101", "111010010010111", "001001001101010", "101101110101101", "100100100100111",
        "101111111101101", "110101101101101", "010101101101010", "110101110100100", "010101101111011", "110101110101101",
        "011100010001110", "111010010010010", "101101101101111", "101101101101010", "101111111111101", "101101010101101",
        "101101010010010", "111001010100111", "111101101101111", "010110010010111", "110001010100111", "110001010001110",
        "101101111001001", "111100110001110", "011100111101111", "111001010010010", "111101111101111", "111101111001110",
        "000000000000000"};

    /** Writes a short message in a tiny pixel font in the middle of the picture. */
    private static void drawText(NativeImage image, String text) {
        int scale = 2, width = (text.length() * 4 - 1) * scale;
        int x0 = (WIDTH - width) / 2, y0 = (HEIGHT - 5 * scale) / 2;
        for (int pass = 0; pass < 2; pass++) {
            int colour = pass == 0 ? 0xFF000000 : 0xFFEAEADC;
            for (int c = 0; c < text.length(); c++) {
                int g = GLYPHS.indexOf(text.charAt(c));
                if (g < 0) continue;
                for (int k = 0; k < 15; k++) {
                    if (BITS[g].charAt(k) != '1') continue;
                    for (int dy = 0; dy < scale; dy++) {
                        for (int dx = 0; dx < scale; dx++) {
                            int px = x0 + (c * 4 + k % 3) * scale + dx + (1 - pass), py = y0 + (k / 3) * scale + dy + (1 - pass);
                            if (px >= 0 && px < WIDTH && py >= 0 && py < HEIGHT) image.setPixel(px, py, colour);
                        }
                    }
                }
            }
        }
    }

    private static int clamp(double value) {
        return (int) Math.max(0, Math.min(255, value));
    }

    private TvScreens() {
    }
}
