package com.example.bunker;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** Neon-lit control deck for the Old TV. */
public final class TvScreen extends Screen {
    private final String selectedType;
    private final String selectedUrl;
    private final boolean modern;
    private EditBox youtube;
    private EditBox twitch;
    private EditBox picture;
    private int panelX;
    private int panelY;

    public TvScreen(BlockPos pos, String type, String url, boolean modern) {
        super(Component.literal(modern ? "TV" : "TELEVISION RECEIVER"));
        this.modern = modern;
        selectedType = type;
        selectedUrl = url;
    }

    @Override
    protected void init() {
        panelX = (width - 344) / 2;
        panelY = (height - 224) / 2;
        int fieldX = panelX + 18;
        int buttonX = panelX + 262;

        youtube = new EditBox(font, fieldX, panelY + 66, 236, 20, Component.literal("YouTube URL"));
        twitch = new EditBox(font, fieldX, panelY + 105, 236, 20, Component.literal("Twitch URL"));
        picture = new EditBox(font, fieldX, panelY + 144, 236, 20, Component.literal("Picture URL"));
        for (EditBox box : new EditBox[]{youtube, twitch, picture}) {
            box.setMaxLength(2048);
            box.setHint(Component.literal("https://..."));
            addRenderableWidget(box);
        }
        if (selectedType.equals("youtube")) youtube.setValue(selectedUrl);
        if (selectedType.equals("twitch")) twitch.setValue(selectedUrl);
        if (selectedType.equals("picture")) picture.setValue(selectedUrl);

        addRenderableWidget(Button.builder(Component.literal(modern ? "Apply" : "TUNE IN"), b -> apply("youtube", youtube.getValue()))
                .bounds(buttonX, panelY + 66, 64, 20).build());
        addRenderableWidget(Button.builder(Component.literal(modern ? "Apply" : "TUNE IN"), b -> apply("twitch", twitch.getValue()))
                .bounds(buttonX, panelY + 105, 64, 20).build());
        addRenderableWidget(Button.builder(Component.literal(modern ? "Apply" : "TUNE IN"), b -> apply("picture", picture.getValue()))
                .bounds(buttonX, panelY + 144, 64, 20).build());
        addRenderableWidget(Button.builder(Component.literal(modern ? "Power off" : "SWITCH OFF SET"), b -> {
            send("tv off");
            onClose();
        }).bounds(panelX + 18, panelY + 184, 170, 22).build());
        addRenderableWidget(Button.builder(Component.literal("CLOSE"), b -> onClose())
                .bounds(panelX + 262, panelY + 184, 64, 22).build());
    }

    private void apply(String type, String rawUrl) {
        String url = rawUrl.trim();
        if (url.isEmpty()) {
            if (type.equals(selectedType)) send("tv clear");
            return;
        }
        if (!(url.startsWith("https://") || url.startsWith("http://")) || url.contains(" ")) return;
        send("tv " + type + " " + url);
    }

    private void send(String command) {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null) client.player.connection.sendCommand(command);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int x = panelX;
        int y = panelY;
        if (modern) {
            graphics.fill(0, 0, width, height, 0xCC080C12);
            graphics.fill(x - 1, y - 1, x + 343, y + 223, 0xFF2A3442);
            graphics.fill(x, y, x + 342, y + 222, 0xFF11161E);
            graphics.fill(x, y, x + 342, y + 3, 0xFF6C8CFF);
            graphics.text(font, "TV", x + 18, y + 14, 0xFFFFFFFF, false);
            graphics.text(font, "Choose what to watch", x + 18, y + 28, 0xFF8FA0B5, false);
            graphics.text(font, "YouTube", x + 18, y + 55, 0xFFE8EEF8, false);
            graphics.text(font, "Twitch", x + 18, y + 94, 0xFFE8EEF8, false);
            graphics.text(font, "Picture", x + 18, y + 133, 0xFFE8EEF8, false);
            graphics.text(font, "Paste a direct link (https preferred)", x + 18, y + 171, 0xFF6E8097, false);
        } else {
            graphics.fill(0, 0, width, height, 0xCC120A04);
            graphics.fill(x - 4, y - 4, x + 346, y + 226, 0xFF4A3018);
            graphics.fill(x - 2, y - 2, x + 344, y + 224, 0xFFB98A4A);
            graphics.fill(x, y, x + 342, y + 222, 0xFF2A1C10);
            for (int c = 0; c < 4; c++) graphics.fill(x + 5 + (c % 2) * 326, y + 5 + (c / 2) * 206, x + 9 + (c % 2) * 326, y + 9 + (c / 2) * 206, 0xFFE8C068);
            graphics.text(font, "~ TELEVISION RECEIVER ~", x + 18, y + 12, 0xFFFFD27A, false);
            graphics.text(font, "SELECT A CHANNEL", x + 18, y + 28, 0xFFB89A6A, false);
            for (int i = 0; i < 3; i++) {
                int cy = y + 58 + i * 39;
                graphics.fill(x + 3, cy - 3, x + 15, cy + 9, 0xFF120A04);
                graphics.text(font, String.valueOf(i + 2), x + 7, cy, 0xFFFFE08A, false);
            }
            graphics.text(font, "CH.2  YOUTUBE", x + 22, y + 55, 0xFFF2E3C8, false);
            graphics.text(font, "CH.3  TWITCH", x + 22, y + 94, 0xFFF2E3C8, false);
            graphics.text(font, "CH.4  PICTURE", x + 22, y + 133, 0xFFF2E3C8, false);
            graphics.text(font, "ENTER A DIRECT LINK", x + 18, y + 171, 0xFF8A6A3A, false);
        }
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
