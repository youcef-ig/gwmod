package com.gwmod;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

import java.util.function.IntConsumer;
import java.util.function.IntFunction;

/** Integer slider with a label, step and custom value formatting. */
final class ValueSlider extends AbstractSliderButton {
    private final String label; private final int min, max, step;
    private final IntFunction<String> fmt; private final IntConsumer onChange;

    ValueSlider(int x, int y, int w, int h, String label, int min, int max, int step, int value,
                IntFunction<String> fmt, IntConsumer onChange) {
        super(x, y, w, h, Component.empty(), (value - min) / (double) (max - min));
        this.label = label; this.min = min; this.max = max; this.step = step; this.fmt = fmt; this.onChange = onChange;
        updateMessage();
    }

    int current() {
        int v = min + (int) Math.round(this.value * (max - min) / step) * step;
        return Math.max(min, Math.min(max, v));
    }

    @Override protected void updateMessage() { setMessage(Component.literal(label + ": " + fmt.apply(current()))); }
    @Override protected void applyValue() { onChange.accept(current()); }
}
