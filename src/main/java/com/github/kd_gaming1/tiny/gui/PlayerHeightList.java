package com.github.kd_gaming1.tiny.gui;

import com.github.kd_gaming1.tiny.config.HeightConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.UUID;

class PlayerHeightList extends ObjectSelectionList<PlayerHeightList.Row> {

    PlayerHeightList(Minecraft minecraft, int width, int height, int y0, int itemHeight) {
        super(minecraft, width, height, y0, itemHeight);
    }

    void setPlayers(List<PlayerInfo> players) {
        this.replaceEntries(players.stream().map(Row::new).toList());
    }

    static class Row extends ObjectSelectionList.Entry<Row> {
        private static final int SLIDER_WIDTH = 70;
        private static final int HANDLE_WIDTH = 6;
        private static final int CHECKBOX_SIZE = 12;

        private final PlayerInfo info;
        private boolean draggingSlider = false;

        Row(PlayerInfo info) {
            this.info = info;
        }

        private int sliderX() {
            return getX() + getWidth() - 8 - CHECKBOX_SIZE - 8 - SLIDER_WIDTH;
        }

        private int checkboxX() {
            return getX() + getWidth() - 8 - CHECKBOX_SIZE;
        }

        private void updateFromMouse(double mouseX) {
            double t = (mouseX - sliderX()) / (double) SLIDER_WIDTH;
            t = Math.max(0, Math.min(1, t));
            float value = (float) (HeightConfig.MIN + t * (HeightConfig.MAX - HeightConfig.MIN));
            HeightConfig.setOtherHeight(info.getProfile().id(), value);
        }

        @Override
        public void extractContent(GuiGraphicsExtractor g, int mouseX, int mouseY, boolean hovered, float partialTick) {
            if (hovered) {
                g.fill(getX(), getY(), getX() + getWidth(), getY() + getHeight(), 0x20FFFFFF);
            }

            PlayerFaceExtractor.extractRenderState(g, info.getSkin(), getContentX(), getContentY(), 16);

            UUID uuid = info.getProfile().id();
            float height = HeightConfig.heightFor(uuid);
            boolean dwarf = HeightConfig.dwarfFor(uuid);
            boolean locked = HeightConfig.serverMode;

            String label = info.getProfile().name() + "  " + String.format("%.2fx", height) + (dwarf ? " D" : "");
            g.text(Minecraft.getInstance().font, label, getContentX() + 20, getContentY() + 4, 0xFFFFFF);

            int trackY = getY() + getHeight() / 2 - 1;
            g.fill(sliderX(), trackY, sliderX() + SLIDER_WIDTH, trackY + 2, locked ? 0xFF555555 : 0xFFAAAAAA);
            double t = (height - HeightConfig.MIN) / (HeightConfig.MAX - HeightConfig.MIN);
            int handleX = sliderX() + (int) (t * (SLIDER_WIDTH - HANDLE_WIDTH));
            g.fill(handleX, getY() + 3, handleX + HANDLE_WIDTH, getY() + getHeight() - 3, locked ? 0xFF888888 : 0xFFFFFFFF);

            int boxX = checkboxX();
            int boxY = getY() + getHeight() / 2 - CHECKBOX_SIZE / 2;
            g.fill(boxX, boxY, boxX + CHECKBOX_SIZE, boxY + CHECKBOX_SIZE, 0xFF000000);
            g.fill(boxX + 1, boxY + 1, boxX + CHECKBOX_SIZE - 1, boxY + CHECKBOX_SIZE - 1, dwarf ? (locked ? 0xFF338833 : 0xFF55FF55) : 0xFF555555);
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            if (HeightConfig.serverMode) {
                return super.mouseClicked(event, doubleClick);
            }

            int boxX = checkboxX();
            int boxY = getY() + getHeight() / 2 - CHECKBOX_SIZE / 2;
            if (event.x() >= boxX && event.x() <= boxX + CHECKBOX_SIZE
                    && event.y() >= boxY && event.y() <= boxY + CHECKBOX_SIZE) {
                UUID uuid = info.getProfile().id();
                HeightConfig.setOtherDwarf(uuid, !HeightConfig.dwarfFor(uuid));
                return true;
            }

            if (event.x() >= sliderX() && event.x() <= sliderX() + SLIDER_WIDTH
                    && event.y() >= getY() && event.y() <= getY() + getHeight()) {
                draggingSlider = true;
                updateFromMouse(event.x());
                return true;
            }

            return super.mouseClicked(event, doubleClick);
        }

        @Override
        public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
            if (HeightConfig.serverMode) {
                return super.mouseDragged(event, dragX, dragY);
            }
            if (draggingSlider) {
                updateFromMouse(event.x());
                return true;
            }
            return super.mouseDragged(event, dragX, dragY);
        }

        @Override
        public boolean mouseReleased(MouseButtonEvent event) {
            draggingSlider = false;
            return super.mouseReleased(event);
        }

        @Override
        public Component getNarration() {
            return Component.literal(info.getProfile().name());
        }
    }
}
