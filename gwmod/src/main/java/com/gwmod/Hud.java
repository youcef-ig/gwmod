package com.gwmod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.List;

/** On-screen giveaway panel, minigame panel and winner banner. */
final class Hud {
    private static final int BG = 0xD00B1220, EDGE = 0xFF2BB5C9, TITLE = 0xFF55E5F5,
        WHITE = 0xFFFFFFFF, DIM = 0xFF8FA3B5, PINK = 0xFFFF77FF, GOLD = 0xFFFFD34D;

    static void render(GwMod m, GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        Font f = mc.font;
        int sw = g.guiWidth(), sh = g.guiHeight();
        long now = System.currentTimeMillis();

        if (m.gw.open) giveaway(m, g, f, sw, sh, now);
        else if (now < m.gameUntil) game(m, g, f, sw, sh);
        if (now < m.winnerUntil) banner(m, g, f, sw, sh);
    }

    private static void box(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, BG);
        g.fill(x, y, x + w, y + 1, EDGE); g.fill(x, y + h - 1, x + w, y + h, EDGE);
        g.fill(x, y, x + 1, y + h, EDGE); g.fill(x + w - 1, y, x + w, y + h, EDGE);
    }

    private static int[] pos(int corner, int w, int h, int sw, int sh) {
        int x = (corner == 0 || corner == 2) ? sw - w - 6 : 6;
        int y = corner < 2 ? 6 : sh - h - 6;
        return new int[]{x, y};
    }

    private static void giveaway(GwMod m, GuiGraphics g, Font f, int sw, int sh, long now) {
        List<String> igns = m.gw.igns();
        int shown = Math.min(4, igns.size());
        int w = 170, h = 56 + Math.max(1, shown) * 11 + 20;
        int[] p = pos(m.hudCorner, w, h, sw, sh);
        int x = p[0], y = p[1];
        box(g, x, y, w, h);

        long left = Math.max(0, m.gw.endAtMs - now);
        int secs = (int) ((left + 999) / 1000);
        String count = igns.size() + (m.gw.max > 0 ? "/" + m.gw.max : "") + " in";

        g.drawString(f, "GIVEAWAY", x + 6, y + 6, TITLE);
        g.drawString(f, count, x + w - 6 - f.width(count), y + 6, WHITE);
        g.drawString(f, GwScreen.mmss(secs), x + 6, y + 19, WHITE);
        g.drawString(f, "!join <username>", x + 50, y + 19, PINK);
        g.drawString(f, "Prize: " + m.gw.prize, x + 6, y + 31, GOLD);

        int bx = x + 6, by = y + 45, bw = w - 12;
        double frac = m.gw.totalMs <= 0 ? 0 : Math.min(1.0, left / (double) m.gw.totalMs);
        g.fill(bx, by, bx + bw, by + 4, 0xFF1B2A3A);
        g.fill(bx, by, bx + (int) (bw * frac), by + 4, EDGE);

        StringBuilder st = new StringBuilder();
        if (m.twitch.connected) st.append("Twitch: ").append(m.twitch.channel);
        if (m.youtube.connected) st.append(st.length() > 0 ? "  |  " : "").append("YouTube");
        boolean on = st.length() > 0;
        g.drawString(f, on ? st + " (live)" : "No chat connected - press G", x + 6, y + h - 12, on ? 0xFF55FF77 : 0xFFFF6B6B);

        if (shown == 0) {
            g.drawString(f, "Waiting for the first !join...", x + 6, y + 56, DIM);
        } else {
            for (int i = 0; i < shown; i++)
                g.drawString(f, igns.get(igns.size() - 1 - i), x + 10, y + 56 + i * 11, i == 0 ? WHITE : DIM);
        }
    }

    private static void game(GwMod m, GuiGraphics g, Font f, int sw, int sh) {
        int w = 170, h = 44;
        int[] p = pos(m.hudCorner, w, h, sw, sh);
        box(g, p[0], p[1], w, h);
        g.drawString(f, "MINIGAME", p[0] + 6, p[1] + 6, TITLE);
        g.drawString(f, m.gameName.toUpperCase(), p[0] + 6, p[1] + 19, WHITE);
        g.drawString(f, m.gamePlayers + " players", p[0] + 6, p[1] + 30, DIM);
    }

    private static void banner(GwMod m, GuiGraphics g, Font f, int sw, int sh) {
        int w = 250, h = 72, x = (sw - w) / 2, y = sh / 5;
        box(g, x, y, w, h);
        g.drawCenteredString(f, "* WINNER *", sw / 2, y + 7, GOLD);
        g.drawCenteredString(f, m.winnerName, sw / 2, y + 21, WHITE);
        g.drawCenteredString(f, "won " + m.winnerPrize + "!", sw / 2, y + 33, TITLE);
        if (m.winnerFrom != null) g.drawCenteredString(f, m.winnerFrom, sw / 2, y + 45, PINK);
        g.drawCenteredString(f, "Youcef's giveaways", sw / 2, y + 59, DIM);
    }
}
