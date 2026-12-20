package com.gwmod;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Youcef's Giveaways (client-side). G = main menu, H = draw winner now (rebind in Controls).
 * Commands: /gw channel <twitch> | start <secs> <prize> | end | entries | games | draw [game] | add <ign> | clear | announce on|off
 */
public final class GwMod implements ClientModInitializer {
    final Giveaway gw = new Giveaway();
    final TwitchChat twitch = new TwitchChat();
    final YouTubeChat youtube = new YouTubeChat();
    private final Random rnd = new Random();
    private final ScheduledExecutorService sched = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "gwmod-sched"); t.setDaemon(true); return t; });
    private boolean announce = false;

    // saved settings
    String twitchChannel = "", youtubeVideo = "", youtubeKey = "";
    int defaultSeconds = 60, minigameSeconds = 20, maxEntrants = 0, hudCorner = 0;
    boolean autoDraw = false;
    String selectedGame = null;
    String defaultPrize = "Giveaway";

    // HUD state
    volatile long gameUntil, winnerUntil;
    volatile String gameName = "", winnerName, winnerFrom, winnerPrize = "";
    volatile int gamePlayers;

    private KeyMapping menuKey, drawKey;

    @Override
    public void onInitializeClient() {
        loadConfig();
        if (!twitchChannel.isBlank()) sched.schedule(() -> connectTwitch(twitchChannel), 4, TimeUnit.SECONDS);
        ClientCommandRegistrationCallback.EVENT.register((d, ctx) -> register(d));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("gwmod", "hud"), (g, dt) -> Hud.render(this, g));

        KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("gwmod", "main"));
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.gwmod.start", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, cat));
        drawKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.gwmod.draw", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, cat));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menuKey.consumeClick()) if (mc.screen == null) mc.setScreen(new GwScreen(this));
            while (drawKey.consumeClick()) if (mc.screen == null) draw(null);
        });
    }

    private void say(String s) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (mc.gui != null) mc.gui.getChat().addMessage(Component.literal("[GW] " + s));
            if (announce && mc.player != null) mc.player.connection.sendChat(s);
        });
    }

    void local(String s) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> { if (mc.gui != null) mc.gui.getChat().addMessage(Component.literal("[GW] " + s)); });
    }

    // ---------- chat connections ----------
    boolean connectTwitch(String input) {
        String ch = Links.twitch(input == null ? "" : input);
        if (!ch.matches("[A-Za-z0-9_]{3,25}")) { local("Type your Twitch channel name or link first (G > Chat links)."); return false; }
        twitchChannel = ch;
        saveConfig();
        twitch.connect(ch, (user, msg) -> {
            String reply = gw.handle("twitch", user, msg);
            if (reply != null) local(reply);
        }, this::local);
        return true;
    }

    void disconnectTwitch() { twitch.disconnect(); local("Disconnected from Twitch."); }

    boolean connectYoutube() {
        String id = Links.youtubeId(youtubeVideo == null ? "" : youtubeVideo);
        if (id == null || youtubeKey.isBlank()) { local("YouTube needs your live-stream link and API key (G > Chat links)."); return false; }
        youtube.connect(id, youtubeKey, (user, msg) -> {
            String reply = gw.handle("youtube", user, msg);
            if (reply != null) local(reply);
        }, this::local);
        return true;
    }

    void disconnectYoutube() { youtube.disconnect(); local("Disconnected from YouTube."); }

    // ---------- saved settings ----------
    private Path cfg() { return FabricLoader.getInstance().getConfigDir().resolve("youcefs-giveaways.properties"); }

    void saveConfig() {
        Properties p = new Properties();
        p.setProperty("twitchChannel", twitchChannel);
        p.setProperty("youtubeVideo", youtubeVideo);
        p.setProperty("youtubeKey", youtubeKey);
        p.setProperty("prize", defaultPrize);
        p.setProperty("entrySeconds", String.valueOf(defaultSeconds));
        p.setProperty("gameSeconds", String.valueOf(minigameSeconds));
        p.setProperty("maxEntrants", String.valueOf(maxEntrants));
        p.setProperty("hudCorner", String.valueOf(hudCorner));
        p.setProperty("autoDraw", String.valueOf(autoDraw));
        p.setProperty("game", selectedGame == null ? "" : selectedGame);
        try (Writer w = Files.newBufferedWriter(cfg())) { p.store(w, "Youcef's Giveaways"); } catch (IOException ignored) {}
    }

    private void loadConfig() {
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(cfg())) { p.load(r); } catch (IOException e) { return; }
        try {
            twitchChannel = p.getProperty("twitchChannel", "");
            youtubeVideo = p.getProperty("youtubeVideo", "");
            youtubeKey = p.getProperty("youtubeKey", "");
            defaultPrize = p.getProperty("prize", defaultPrize);
            defaultSeconds = Integer.parseInt(p.getProperty("entrySeconds", String.valueOf(defaultSeconds)));
            minigameSeconds = Integer.parseInt(p.getProperty("gameSeconds", String.valueOf(minigameSeconds)));
            maxEntrants = Integer.parseInt(p.getProperty("maxEntrants", String.valueOf(maxEntrants)));
            hudCorner = Integer.parseInt(p.getProperty("hudCorner", String.valueOf(hudCorner))) % 4;
            autoDraw = Boolean.parseBoolean(p.getProperty("autoDraw", "false"));
            String g = p.getProperty("game", ""); selectedGame = g.isEmpty() ? null : g;
        } catch (NumberFormatException ignored) {}
    }

    // ---------- commands ----------
    private void register(CommandDispatcher<FabricClientCommandSource> d) {
        d.register(ClientCommands.literal("gw")
            .then(ClientCommands.literal("channel").then(ClientCommands.argument("name", StringArgumentType.word()).executes(c -> {
                connectTwitch(StringArgumentType.getString(c, "name")); return 1; })))
            .then(ClientCommands.literal("start").then(ClientCommands.argument("seconds", IntegerArgumentType.integer(5, 3600))
                .then(ClientCommands.argument("prize", StringArgumentType.greedyString()).executes(c -> {
                    startGiveaway(IntegerArgumentType.getInteger(c, "seconds"), StringArgumentType.getString(c, "prize"));
                    return 1; }))))
            .then(ClientCommands.literal("end").executes(c -> { gw.close(); local("Entries closed (" + gw.entries.size() + ")."); return 1; }))
            .then(ClientCommands.literal("entries").executes(c -> { local(gw.entries.size() + " entrants: " + String.join(", ", gw.igns())); return 1; }))
            .then(ClientCommands.literal("games").executes(c -> { Games.ALL.forEach(g -> local(g.name() + " - " + g.desc())); return 1; }))
            .then(ClientCommands.literal("clear").executes(c -> { gw.entries.clear(); local("Entries cleared."); return 1; }))
            .then(ClientCommands.literal("add").then(ClientCommands.argument("ign", StringArgumentType.word()).executes(c -> {
                String ign = StringArgumentType.getString(c, "ign"); gw.entries.put("manual:" + ign.toLowerCase(), ign); local("Added " + ign); return 1; })))
            .then(ClientCommands.literal("announce").then(ClientCommands.argument("on", StringArgumentType.word()).executes(c -> {
                announce = StringArgumentType.getString(c, "on").equalsIgnoreCase("on"); local("Announce to server chat: " + announce); return 1; })))
            .then(ClientCommands.literal("draw").executes(c -> draw(null))
                .then(ClientCommands.argument("game", StringArgumentType.word()).executes(c -> draw(StringArgumentType.getString(c, "game")))))
        );
    }

    // ---------- giveaway flow ----------
    void startGiveaway(int secs, String prize) {
        gw.start(prize);
        gw.max = maxEntrants;
        gw.totalMs = secs * 1000L;
        gw.endAtMs = System.currentTimeMillis() + gw.totalMs;
        say("GIVEAWAY: " + prize + "! Type  !join YourUsername  in chat. Closes in " + secs + "s.");
        sched.schedule(() -> {
            if (!gw.open) return;
            gw.close();
            say("Entries closed: " + gw.entries.size() + " entrants.");
            if (autoDraw && gw.entries.size() >= 2) draw(null);
            else say("Press H or /gw draw to pick the winner.");
        }, secs, TimeUnit.SECONDS);
    }

    void showLastWinner() {
        if (winnerName != null) winnerUntil = System.currentTimeMillis() + 8000;
        else local("No winner yet.");
    }

    int draw(String name) {
        List<String> p = gw.igns();
        if (p.size() < 2) { local("Need at least 2 entrants."); return 0; }
        gw.close();
        if (name == null) name = selectedGame;
        Games.Game game = name == null ? Games.random(rnd) : Games.find(name);
        if (game == null) { local("Unknown game. Use /gw games"); return 0; }
        Games.Outcome out = game.play(p, rnd);

        gameName = game.name(); gamePlayers = p.size();
        say("Minigame: " + game.name().toUpperCase() + " - " + game.desc());
        long step = Math.max(500L, minigameSeconds * 1000L / (out.lines().size() + 1));
        long t = step;
        for (String line : out.lines()) { String l = line; sched.schedule(() -> say(l), t, TimeUnit.MILLISECONDS); t += step; }
        gameUntil = System.currentTimeMillis() + t;

        String winner = out.winner(), prize = gw.prize;
        sched.schedule(() -> {
            winnerName = winner; winnerPrize = prize; winnerFrom = null;
            for (Map.Entry<String, String> e : gw.entries.entrySet())
                if (e.getValue().equals(winner)) { winnerFrom = gw.labels.get(e.getKey()); break; }
            winnerUntil = System.currentTimeMillis() + 10000;
            say("WINNER: " + winner + " wins " + prize + "! GG");
        }, t, TimeUnit.MILLISECONDS);
        return 1;
    }
}
