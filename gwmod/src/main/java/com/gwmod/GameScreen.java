package com.gwmod;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Pick the minigame (or Random). Hover a game to read what it does. */
final class GameScreen extends Screen {
    private final Screen parent; private final GwMod mod;

    GameScreen(Screen parent, GwMod mod) { super(Component.literal("Choose minigame")); this.parent = parent; this.mod = mod; }

    @Override
    protected void init() {
        int cx = this.width / 2, y = this.height / 2 - 96;
        addRenderableWidget(new StringWidget(cx - 100, y, 200, 10, Component.literal("== CHOOSE MINIGAME =="), this.font)); y += 16;

        addRenderableWidget(game(null, "Random", "A different minigame each time", cx - 100, y, 200)); y += 22;
        for (int i = 0; i < Games.ALL.size(); i++) {
            Games.Game g = Games.ALL.get(i);
            addRenderableWidget(game(g.name(), g.name(), g.desc(), cx - 100 + (i % 2) * 102, y, 98));
            if (i % 2 == 1) y += 22;
        }
        if (Games.ALL.size() % 2 == 1) y += 22;
        y += 4;
        addRenderableWidget(Button.builder(Component.literal("Back"), b -> onClose()).bounds(cx - 100, y, 200, 20).build());
    }

    private Button game(String id, String label, String desc, int x, int y, int w) {
        boolean sel = (id == null && mod.selectedGame == null) || (id != null && id.equalsIgnoreCase(mod.selectedGame));
        Button b = Button.builder(Component.literal(sel ? "> " + label + " <" : label), btn -> {
            mod.selectedGame = id; mod.saveConfig(); onClose();
        }).bounds(x, y, w, 20).build();
        b.setTooltip(Tooltip.create(Component.literal(desc)));
        return b;
    }

    @Override
    public void onClose() { minecraft.setScreen(parent); }
}
