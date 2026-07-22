package com.github.kd_gaming1.scaleme.gui;

import com.github.kd_gaming1.scaleme.config.HeightConfig;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

class HeightSlider extends AbstractSliderButton {
    private final String label;
    private final Consumer<Float> onChange;

    HeightSlider(int x, int y, int width, int height, String label, float initialHeight, Consumer<Float> onChange) {
        super(x, y, width, height, Component.empty(), normalize(initialHeight));
        this.label = label;
        this.onChange = onChange;
        this.updateMessage();
    }

    private static double normalize(float height) {
        return (height - HeightConfig.MIN) / (HeightConfig.MAX - HeightConfig.MIN);
    }

    float currentHeight() {
        return (float) (HeightConfig.MIN + this.value * (HeightConfig.MAX - HeightConfig.MIN));
    }

    @Override
    protected void updateMessage() {
        this.setMessage(Component.literal(label + ": " + String.format("%.2fx", currentHeight())));
    }

    @Override
    protected void applyValue() {
        onChange.accept(currentHeight());
    }
}
