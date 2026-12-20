package com.gwmod;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Extras: max entrants, auto-draw, HUD corner, replay last winner. */
final class OptionsScreen extends Screen {
    private final Screen parent; private final GwMod mod;

    OptionsScreen(Screen parent, GwMod mod) { super(Component.literal("Options")); this.parent = parent; this.mod = mod; }

    @Override
    protected void init() {
        int cx = this.width / 2, y = this.height / 2 - 66;
        addRenderableWidget(new StringWidget(cx - 100, y, 200, 10, Component.literal("== OPTIONS =="), this.font)); y += 18;

        addRenderableWidget(new ValueSlider(cx - 100, y, 200, 20, "Max entrants", 0, 500, 5, mod.maxEntrants,
            v -> v == 0 ? "No limit" : String.valueOf(v), v -> { mod.maxEntrants = v; mod.saveConfig(); })); y += 24;

        addRenderableWidget(Button.builder(auto(), b -> { mod.autoDraw = !mod.autoDraw; mod.saveConfig(); b.setMessage(auto()); })
            .bounds(cx - 100, y, 200, 20).build()); y += 24;

        addRenderableWidget(Button.builder(corner(), b -> { mod.hudCorner = (mod.hudCorner + 1) % 4; mod.saveConfig(); b.setMessage(corner()); })
            .bounds(cx - 100, y, 200, 20).build()); y += 24;

        addRenderableWidget(Button.builder(Component.literal("Show last winner"), b -> { minecraft.setScreen(null); mod.showLastWinner(); })
            .bounds(cx - 100, y, 200, 20).build()); y += 28;

        addRenderableWidget(Button.builder(Component.literal("Back"), b -> onClose()).bounds(cx - 100, y, 200, 20).build());
    }

    private Component auto() { return Component.literal("Auto-draw when entries close: " + (mod.autoDraw ? "ON" : "OFF")); }
    private Component corner() { return Component.literal("Panel position: " + GwScreen.CORNERS[mod.hudCorner]); }

    @Override
    public void onClose() { minecraft.setScreen(parent); }
}
