package com.gwmod;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Entry time, minigame length, max entrants, auto-draw, HUD corner. */
public final class TimeScreen extends Screen {
    private final GwMod mod;
    TimeScreen(GwMod mod) { super(Component.literal("Timers")); this.mod = mod; }

    @Override
    protected void init() {
        int cx = this.width / 2, y = this.height / 2 - 80;
        addRenderableWidget(new StringWidget(cx - 110, y, 220, 10, Component.literal("== TIMERS & OPTIONS =="), this.font)); y += 18;

        addRenderableWidget(new ValueSlider(cx - 110, y, 220, 20, "Entry time", 10, 600, 5, mod.defaultSeconds, GwScreen::mmss, v -> mod.defaultSeconds = v)); y += 24;
        addRenderableWidget(new ValueSlider(cx - 110, y, 220, 20, "Minigame length", 10, 180, 5, mod.minigameSeconds, GwScreen::mmss, v -> mod.minigameSeconds = v)); y += 24;
        addRenderableWidget(new ValueSlider(cx - 110, y, 220, 20, "Max entrants", 0, 500, 5, mod.maxEntrants, v -> v == 0 ? "No limit" : String.valueOf(v), v -> mod.maxEntrants = v)); y += 28;

        addRenderableWidget(Button.builder(auto(), b -> { mod.autoDraw = !mod.autoDraw; b.setMessage(auto()); })
            .bounds(cx - 110, y, 220, 20).build()); y += 24;
        addRenderableWidget(Button.builder(corner(), b -> { mod.hudCorner = (mod.hudCorner + 1) % 4; b.setMessage(corner()); })
            .bounds(cx - 110, y, 220, 20).build()); y += 30;

        addRenderableWidget(Button.builder(Component.literal("Back"), b -> onClose()).bounds(cx - 110, y, 220, 20).build());
    }

    private Component auto() { return Component.literal("Auto-draw when entries close: " + (mod.autoDraw ? "ON" : "OFF")); }
    private Component corner() { return Component.literal("On-screen panel: " + GwScreen.CORNERS[mod.hudCorner]); }

    @Override public void onClose() { mod.saveConfig(); this.minecraft.setScreen(new GwScreen(mod)); }
}
