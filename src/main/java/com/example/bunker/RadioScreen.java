package com.example.bunker;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** Station tuner for the old radios. */
public final class RadioScreen extends Screen {
    private static final String[][] PRESETS = {
            {"SOMAFM GROOVE SALAD", "https://ice1.somafm.com/groovesalad-128-mp3"},
            {"SOMAFM DRONE ZONE", "https://ice1.somafm.com/dronezone-128-mp3"},
            {"RADIO PARADISE", "https://stream.radioparadise.com/mp3-128"},
    };
    private final BlockPos pos;
    private final String currentUrl;
    private EditBox url;
    private int panelX;
    private int panelY;

    public RadioScreen(BlockPos pos, String currentUrl) {
        super(Component.literal("OLD RADIO // TUNER"));
        this.pos = pos;
        this.currentUrl = currentUrl;
    }

    @Override
    protected void init() {
        panelX = (width - 344) / 2;
        panelY = (height - 214) / 2;
        url = new EditBox(font, panelX + 18, panelY + 66, 236, 20, Component.literal("Stream URL"));
        url.setMaxLength(2048);
        url.setHint(Component.literal("https://... radio stream"));
        url.setValue(currentUrl);
        addRenderableWidget(url);
        addRenderableWidget(Button.builder(Component.literal("TUNE"), b -> tune(url.getValue()))
                .bounds(panelX + 262, panelY + 66, 64, 20).build());
        for (int i = 0; i < PRESETS.length; i++) {
            String[] preset = PRESETS[i];
            addRenderableWidget(Button.builder(Component.literal(preset[0]), b -> {
                url.setValue(preset[1]);
                tune(preset[1]);
            }).bounds(panelX + 18, panelY + 108 + i * 24, 308, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("TURN OFF"), b -> {
            send("radio off");
            onClose();
        }).bounds(panelX + 18, panelY + 184, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("CLOSE"), b -> onClose())
                .bounds(panelX + 262, panelY + 184, 64, 20).build());
    }

    private void tune(String raw) {
        String value = raw.trim();
        if (value.isEmpty()) send("radio clear");
        else if ((value.startsWith("https://") || value.startsWith("http://")) && !value.contains(" ")) send("radio url " + value);
    }

    private void send(String command) {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null) client.player.connection.sendCommand(command);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0xB9100804);
        int x = panelX, y = panelY;
        graphics.fill(x - 2, y - 2, x + 346, y + 216, 0xFFC98A2E);
        graphics.fill(x, y, x + 342, y + 214, 0xFF1E140C);
        graphics.fill(x + 1, y + 1, x + 341, y + 42, 0xFF2D1D10);
        graphics.text(font, "BUNKER RADIO", x + 18, y + 13, 0xFFFFC95E, false);
        String status = RadioPlayers.status(pos);
        graphics.text(font, "STATUS: " + (status.isEmpty() ? (currentUrl.isEmpty() ? "NO STATION" : "...") : status), x + 18, y + 28, 0xFFB79A72, false);
        graphics.text(font, "STREAM LINK (MP3 / AAC / ICECAST)", x + 18, y + 55, 0xFFF2E3C8, false);
        graphics.text(font, "PRESETS", x + 18, y + 96, 0xFFF2E3C8, false);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
