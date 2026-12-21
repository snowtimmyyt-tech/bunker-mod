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
    private final boolean modern;
    private EditBox url;
    private int panelX;
    private int panelY;

    public RadioScreen(BlockPos pos, String currentUrl, boolean modern) {
        super(Component.literal(modern ? "RADIO" : "WIRELESS SET"));
        this.modern = modern;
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
        addRenderableWidget(Button.builder(Component.literal(modern ? "PLAY" : "TUNE"), b -> tune(url.getValue()))
                .bounds(panelX + 262, panelY + 66, 64, 20).build());
        for (int i = 0; i < PRESETS.length; i++) {
            String[] preset = PRESETS[i];
            addRenderableWidget(Button.builder(Component.literal(preset[0]), b -> {
                url.setValue(preset[1]);
                tune(preset[1]);
            }).bounds(panelX + 18, panelY + 108 + i * 24, 308, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal(modern ? "POWER OFF" : "SWITCH OFF"), b -> {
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
        int x = panelX, y = panelY;
        String status = RadioPlayers.status(pos);
        String state = status.isEmpty() ? (currentUrl.isEmpty() ? "NO STATION" : "...") : status;
        if (modern) {
            graphics.fill(0, 0, width, height, 0xCC0A0E14);
            graphics.fill(x - 1, y - 1, x + 343, y + 215, 0xFF2A3442);
            graphics.fill(x, y, x + 342, y + 214, 0xFF121820);
            graphics.fill(x, y, x + 342, y + 3, 0xFF3DDCD3);
            graphics.text(font, "RADIO", x + 18, y + 14, 0xFFFFFFFF, false);
            graphics.fill(x + 250, y + 12, x + 326, y + 26, state.equals("ON AIR") ? 0xFF1F8F5A : 0xFF3A4452);
            graphics.text(font, state, x + 256, y + 15, 0xFFFFFFFF, false);
            for (int i = 0; i < 5; i++) graphics.fill(x + 18 + i * 5, y + 38 - i * 2, x + 21 + i * 5, y + 40, status.equals("ON AIR") ? 0xFF3DDCD3 : 0xFF3A4452);
            graphics.text(font, "Stream link", x + 18, y + 55, 0xFF9FB0C3, false);
            graphics.text(font, "Presets", x + 18, y + 96, 0xFF9FB0C3, false);
        } else {
            graphics.fill(0, 0, width, height, 0xCC120A04);
            graphics.fill(x - 4, y - 4, x + 346, y + 218, 0xFF5A3A1A);
            graphics.fill(x - 2, y - 2, x + 344, y + 216, 0xFFC98A2E);
            graphics.fill(x, y, x + 342, y + 214, 0xFF2B1B0E);
            for (int c = 0; c < 4; c++) graphics.fill(x + 5 + (c % 2) * 326, y + 5 + (c / 2) * 198, x + 9 + (c % 2) * 326, y + 9 + (c / 2) * 198, 0xFFE8C068);
            graphics.text(font, "~ WIRELESS SET ~", x + 18, y + 12, 0xFFFFC95E, false);
            graphics.fill(x + 18, y + 26, x + 324, y + 40, 0xFF120A04);
            for (int i = 0; i <= 40; i++) graphics.fill(x + 22 + i * 7, y + 28, x + 23 + i * 7, y + (i % 5 == 0 ? 38 : 33), 0xFFB89A5A);
            int needle = 22 + (state.equals("ON AIR") ? 160 + (Math.abs(currentUrl.hashCode()) % 100) : 6);
            graphics.fill(x + needle, y + 27, x + needle + 2, y + 39, 0xFFE0402A);
            graphics.text(font, state, x + 250, y + 12, state.equals("ON AIR") ? 0xFFFFE08A : 0xFF8A6A3A, false);
            graphics.text(font, "STATION LINK", x + 18, y + 55, 0xFFF2E3C8, false);
            graphics.text(font, "KNOWN STATIONS", x + 18, y + 96, 0xFFF2E3C8, false);
        }
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
