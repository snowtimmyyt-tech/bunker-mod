package com.example.bunker;

import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Random;

/** One picture per switched-on TV, redrawn every tick with static, scan lines and a rolling bar. */
public final class TvScreens {
    private static final int WIDTH = 128;
    private static final int HEIGHT = 96;
    private static final Map<BlockPos, Screen> SCREENS = new HashMap<>();
    private static final boolean HAS_WATERMEDIA = FabricLoader.getInstance().isModLoaded("watermedia");
    private static final Random RANDOM = new Random();
    private static Object lastLevel;
    private static int counter;

    private static final class Screen {
        final Identifier id;
        final DynamicTexture texture;
        String url = "";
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

    /** Called by the renderer. Returns the texture to draw for this TV. */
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
            if (!tv.url().equals(screen.url)) {
                screen.stopVideo();
                screen.url = tv.url();
                if (HAS_WATERMEDIA && !screen.url.isEmpty()) screen.video = new TvVideo(screen.url);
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

    private static boolean draw(Screen screen) {
        int[] pixels = new int[WIDTH * HEIGHT];
        boolean picture = screen.video != null && screen.video.frame(pixels, WIDTH, HEIGHT);
        int bar = screen.ticks * 3 % (HEIGHT + 30) - 15;
        NativeImage image = screen.texture.getPixels();
        for (int y = 0; y < HEIGHT; y++) {
            double line = (y % 3 == 0 ? 0.55 : 1.0) * (Math.abs(y - bar) < 7 ? 1.25 : 1.0);
            for (int x = 0; x < WIDTH; x++) {
                int colour = pixels[y * WIDTH + x];
                int grain = picture ? RANDOM.nextInt(31) - 15 : 0;
                int noise = picture ? 0 : 30 + RANDOM.nextInt(200);
                int r = picture ? (colour >> 16 & 255) + grain : noise;
                int g = picture ? (colour >> 8 & 255) + grain : noise;
                int b = picture ? (colour & 255) + grain : noise;
                image.setPixel(x, y, 0xFF000000 | clamp(r * line) << 16 | clamp(g * line) << 8 | clamp(b * line));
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
