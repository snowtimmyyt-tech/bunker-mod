package com.example.bunker;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** Neon-lit control deck for the Old TV. */
public final class TvScreen extends Screen {
    private final BlockPos tvPos;
    private final String selectedType;
    private final String selectedUrl;
    private EditBox youtube;
    private EditBox twitch;
    private EditBox picture;
    private int panelX;
    private int panelY;

    public TvScreen(BlockPos pos, String type, String url) {
        super(Component.literal("OLD TV // SIGNAL CONTROL"));
        tvPos = pos;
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

        addRenderableWidget(Button.builder(Component.literal("APPLY"), b -> apply("youtube", youtube.getValue()))
                .bounds(buttonX, panelY + 66, 64, 20).build());
        addRenderableWidget(Button.builder(Component.literal("APPLY"), b -> apply("twitch", twitch.getValue()))
                .bounds(buttonX, panelY + 105, 64, 20).build());
        addRenderableWidget(Button.builder(Component.literal("APPLY"), b -> apply("picture", picture.getValue()))
                .bounds(buttonX, panelY + 144, 64, 20).build());
        addRenderableWidget(Button.builder(Component.literal("⏻  TURN OFF TV"), b -> {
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
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0xB9000710);
        int x = panelX;
        int y = panelY;
        graphics.fill(x - 2, y - 2, x + 346, y + 226, 0xFF22D3C5);
        graphics.fill(x, y, x + 342, y + 222, 0xFF101A27);
        graphics.fill(x + 1, y + 1, x + 341, y + 42, 0xFF18283A);
        graphics.fill(x + 14, y + 48, x + 328, y + 49, 0xFF31536A);
        graphics.drawString(font, "BUNKER BROADCAST SYSTEM", x + 18, y + 13, 0xFF69F5E5, false);
        graphics.drawString(font, "CRT-01  //  SOURCE ROUTER", x + 18, y + 28, 0xFF91A8BC, false);
        graphics.drawString(font, "YOUTUBE SIGNAL", x + 18, y + 55, 0xFFE8F4FF, false);
        graphics.drawString(font, "TWITCH SIGNAL", x + 18, y + 94, 0xFFE8F4FF, false);
        graphics.drawString(font, "PICTURE FEED", x + 18, y + 133, 0xFFE8F4FF, false);
        graphics.drawString(font, "ENTER A DIRECT LINK  //  HTTPS PREFERRED", x + 18, y + 171, 0xFF7D93A8, false);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
