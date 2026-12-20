package com.gwmod;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Second menu: paste your Twitch / YouTube links so the mod can track your chat. */
final class LinksScreen extends Screen {
    private final Screen parent; private final GwMod mod;
    private EditBox twitch, ytVideo, ytKey;

    LinksScreen(Screen parent, GwMod mod) { super(Component.literal("Chat links")); this.parent = parent; this.mod = mod; }

    private void label(int cx, int y, String t) {
        addRenderableWidget(new StringWidget(cx - 100, y, 200, 10, Component.literal(t), this.font));
    }

    @Override
    protected void init() {
        int cx = this.width / 2, y = this.height / 2 - 84;
        label(cx, y, "== CHAT LINKS =="); y += 16;

        label(cx, y, "Twitch: your channel link or name"); y += 11;
        twitch = new EditBox(this.font, cx - 100, y, 200, 20, Component.literal("Twitch"));
        twitch.setMaxLength(120); twitch.setValue(mod.twitchChannel); addRenderableWidget(twitch); y += 26;

        label(cx, y, "YouTube: link to your LIVE stream"); y += 11;
        ytVideo = new EditBox(this.font, cx - 100, y, 200, 20, Component.literal("YouTube"));
        ytVideo.setMaxLength(200); ytVideo.setValue(mod.youtubeVideo); addRenderableWidget(ytVideo); y += 26;

        label(cx, y, "YouTube API key (free, see README)"); y += 11;
        ytKey = new EditBox(this.font, cx - 100, y, 200, 20, Component.literal("API key"));
        ytKey.setMaxLength(100); ytKey.setValue(mod.youtubeKey); addRenderableWidget(ytKey); y += 26;

        label(cx, y, "TikTok: not supported yet"); y += 22;

        addRenderableWidget(Button.builder(Component.literal("Save"), b -> saveAndBack()).bounds(cx - 100, y, 98, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Back"), b -> onClose()).bounds(cx + 2, y, 98, 20).build());
    }

    private void saveAndBack() {
        mod.twitchChannel = Links.twitch(twitch.getValue());
        String v = ytVideo.getValue().trim();
        if (!v.isEmpty()) {
            String id = Links.youtubeId(v);
            if (id == null) { mod.local("That doesn't look like a YouTube link. Use the link of your live stream."); return; }
            v = id;
        }
        mod.youtubeVideo = v;
        mod.youtubeKey = ytKey.getValue().trim();
        mod.saveConfig();
        onClose();
    }

    @Override
    public void onClose() { minecraft.setScreen(parent); }
}
