package com.github.kd_gaming1.tiny.gui;

import com.github.kd_gaming1.tiny.config.HeightConfig;
import com.github.kd_gaming1.tiny.server.ServerConfig;
import com.github.kd_gaming1.tiny.server.ServerSync;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

import java.util.List;

public class HeightScreen extends Screen {
    private final Screen parent;
    private final float originalOwnHeight;
    private final boolean originalOwnDwarf;

    private HeightSlider ownSlider;
    private Checkbox ownDwarfBox;
    private Checkbox serverModeBox;
    private Button refreshButton;
    private EditBox search;
    private PlayerHeightList list;

    public HeightScreen(Screen parent) {
        super(Component.literal("Tiny"));
        this.parent = parent;
        this.originalOwnHeight = HeightConfig.ownHeight;
        this.originalOwnDwarf = HeightConfig.ownDwarf;
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;

        this.ownSlider = this.addRenderableWidget(new HeightSlider(
                centerX - 160, 24, 200, 20,
                "Your Height", HeightConfig.ownHeight, HeightConfig::setOwnHeight));

        this.ownDwarfBox = this.addRenderableWidget(Checkbox.builder(Component.literal("Dwarf Mode"), this.font)
                .pos(centerX + 50, 26)
                .maxWidth(110)
                .selected(HeightConfig.ownDwarf)
                .onValueChange((box, selected) -> HeightConfig.setOwnDwarf(selected))
                .build());

        this.search = this.addRenderableWidget(new EditBox(this.font, centerX - 100, 54, 200, 20, Component.literal("Search")));
        this.search.setHint(Component.literal("Search players..."));
        this.search.setResponder(this::refreshList);

        int listY0 = 80;
        boolean serverEligible = ServerConfig.isConfigured() && Minecraft.getInstance().player != null
                && ServerConfig.isPremiumUuid(Minecraft.getInstance().getUser().getProfileId());
        if (serverEligible) {
            this.serverModeBox = this.addRenderableWidget(Checkbox.builder(Component.literal("Use Shared Server"), this.font)
                    .pos(centerX - 160, 80)
                    .maxWidth(150)
                    .selected(HeightConfig.serverMode)
                    .onValueChange((box, selected) -> HeightConfig.setServerMode(selected))
                    .build());

            this.refreshButton = this.addRenderableWidget(Button.builder(Component.literal("Refresh"), b -> onRefresh())
                    .bounds(centerX + 10, 80, 100, 20)
                    .build());

            listY0 = 106;
        }

        this.list = this.addRenderableWidget(new PlayerHeightList(
                Minecraft.getInstance(), this.width - 40, this.height - listY0 - 40, listY0, 24));
        this.list.setX(20);

        refreshList("");

        this.addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> onCancel())
                .bounds(centerX - 105, this.height - 28, 100, 20)
                .build());

        this.addRenderableWidget(Button.builder(Component.literal("Save & Quit"), b -> onSaveAndQuit())
                .bounds(centerX + 5, this.height - 28, 100, 20)
                .build());
    }

    private void refreshList(String query) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null) {
            this.list.setPlayers(List.of());
            return;
        }

        String needle = query.toLowerCase();
        List<PlayerInfo> filtered = mc.getConnection().getOnlinePlayers().stream()
                .filter(info -> mc.player == null || !info.getProfile().id().equals(mc.player.getGameProfile().id()))
                .filter(info -> info.getProfile().name().toLowerCase().contains(needle))
                .sorted((a, b) -> a.getProfile().name().compareToIgnoreCase(b.getProfile().name()))
                .toList();

        this.list.setPlayers(filtered);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, 0xC0101010);
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        g.centeredText(this.font, this.title, this.width / 2, 8, 0xFFFFFF);
    }

    private void onCancel() {
        HeightConfig.ownHeight = originalOwnHeight;
        HeightConfig.ownDwarf = originalOwnDwarf;
        HeightConfig.save();
        Minecraft.getInstance().gui.setScreen(parent);
    }

    private void onSaveAndQuit() {
        HeightConfig.save();
        if (HeightConfig.serverMode) {
            var mc = Minecraft.getInstance();
            if (mc.player != null) {
                ServerSync.pushOwnHeight(mc.getUser().getProfileId(), HeightConfig.ownHeight, HeightConfig.ownDwarf, true);
            }
        }
        Minecraft.getInstance().gui.setScreen(parent);
    }

    @Override
    public void onClose() {
        onCancel();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.refreshButton != null) {
            long remaining = ServerSync.refreshCooldownRemaining();
            this.refreshButton.active = remaining <= 0;
            this.refreshButton.setMessage(Component.literal(remaining <= 0 ? "Refresh" : "Refresh (" + (remaining / 1000 + 1) + "s)"));
        }
    }

    private void onRefresh() {
        var mc = Minecraft.getInstance();
        if (mc.player == null) return;

        ServerSync.refresh(mc.getUser().getProfileId(), () -> Minecraft.getInstance().schedule(() -> {
            var current = Minecraft.getInstance().player;
            if (current != null) {
                current.sendSystemMessage(Component.literal("§e[Tiny] Still loading data, this might take a moment..."));
            }
        }), result -> Minecraft.getInstance().schedule(() -> {
            refreshList(this.search.getValue());
            var current = Minecraft.getInstance().player;
            if (current != null) {
                current.sendSystemMessage(Component.literal((result.success() ? "§a[Tiny] " : "§c[Tiny] ") + result.message()));
            }
        }));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
