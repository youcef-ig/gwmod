package com.gwmod;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** MAIN MENU (press G): go-live buttons, links, prize, entry time + minigame time, minigame picker, start. */
public final class GwScreen extends Screen {
    static final String[] CORNERS = {"Top right", "Top left", "Bottom right", "Bottom left"};
    private final GwMod mod;
    private EditBox prize;
    private int entrySecs, gameSecs;

    GwScreen(GwMod mod) {
        super(Component.literal("Youcef's Giveaways"));
        this.mod = mod;
        entrySecs = mod.defaultSeconds; gameSecs = mod.minigameSeconds;
    }

    static String mmss(int s) { return (s / 60) + ":" + String.format("%02d", s % 60); }

    private void label(int cx, int y, String t) {
        addRenderableWidget(new StringWidget(cx - 100, y, 200, 10, Component.literal(t), this.font));
    }

    @Override
    protected void init() {
        int cx = this.width / 2, y = this.height / 2 - 108;
        label(cx, y, "== YOUCEF'S GIVEAWAYS =="); y += 16;

        label(cx, y, "Go live: tap to track your chat"); y += 11;
        addRenderableWidget(Button.builder(Component.literal(mod.twitch.connected ? "Twitch ON" : "Twitch OFF"), b -> {
            if (mod.twitch.connected) { mod.disconnectTwitch(); b.setMessage(Component.literal("Twitch OFF")); }
            else if (mod.twitchChannel.isBlank()) { save(); minecraft.setScreen(new LinksScreen(this, mod)); }
            else if (mod.connectTwitch(mod.twitchChannel)) b.setMessage(Component.literal("Twitch..."));
        }).bounds(cx - 100, y, 66, 20).build());
        addRenderableWidget(Button.builder(Component.literal(mod.youtube.connected ? "YouTube ON" : "YouTube OFF"), b -> {
            if (mod.youtube.connected) { mod.disconnectYoutube(); b.setMessage(Component.literal("YouTube OFF")); }
            else if (mod.youtubeVideo.isBlank() || mod.youtubeKey.isBlank()) { save(); minecraft.setScreen(new LinksScreen(this, mod)); }
            else if (mod.connectYoutube()) b.setMessage(Component.literal("YouTube..."));
        }).bounds(cx - 32, y, 66, 20).build());
        Button tt = Button.builder(Component.literal("TikTok -"), b -> {}).bounds(cx + 36, y, 64, 20).build();
        tt.active = false;
        addRenderableWidget(tt); y += 24;

        addRenderableWidget(Button.builder(Component.literal("Chat links (paste your links)"), b -> { save(); minecraft.setScreen(new LinksScreen(this, mod)); })
            .bounds(cx - 100, y, 200, 20).build()); y += 26;

        label(cx, y, "Prize"); y += 11;
        prize = new EditBox(this.font, cx - 100, y, 200, 20, Component.literal("Prize"));
        prize.setMaxLength(60); prize.setValue(mod.defaultPrize); addRenderableWidget(prize); y += 24;

        addRenderableWidget(new ValueSlider(cx - 100, y, 200, 20, "Entry time", 10, 600, 5, entrySecs, GwScreen::mmss, v -> entrySecs = v)); y += 24;
        addRenderableWidget(new ValueSlider(cx - 100, y, 200, 20, "Minigame time", 10, 180, 5, gameSecs, GwScreen::mmss, v -> gameSecs = v)); y += 26;

        addRenderableWidget(Button.builder(Component.literal("Minigame: " + (mod.selectedGame == null ? "Random" : mod.selectedGame) + "  >"),
            b -> { save(); minecraft.setScreen(new GameScreen(this, mod)); }).bounds(cx - 100, y, 132, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Options"), b -> { save(); minecraft.setScreen(new OptionsScreen(this, mod)); })
            .bounds(cx + 34, y, 66, 20).build()); y += 28;

        addRenderableWidget(Button.builder(Component.literal("START GIVEAWAY"), b -> { save(); onClose(); mod.startGiveaway(mod.defaultSeconds, mod.defaultPrize); })
            .bounds(cx - 100, y, 98, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Draw now"), b -> { save(); onClose(); mod.draw(null); })
            .bounds(cx + 2, y, 98, 20).build());
    }

    private void save() {
        mod.defaultPrize = prize.getValue().isBlank() ? "Giveaway" : prize.getValue().trim();
        mod.defaultSeconds = entrySecs; mod.minigameSeconds = gameSecs;
        mod.saveConfig();
    }

    @Override
    public void onClose() { save(); super.onClose(); }
}
