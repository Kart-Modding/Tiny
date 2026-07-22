package com.github.kd_gaming1.tiny;

import com.github.kd_gaming1.tiny.command.Commands;
import com.github.kd_gaming1.tiny.config.HeightConfig;
import com.github.kd_gaming1.tiny.server.ServerConfig;
import com.github.kd_gaming1.tiny.server.ServerSync;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Tiny implements ClientModInitializer {

    public static final String MOD_ID = "tiny";
    public static final Logger LOGGER = LoggerFactory.getLogger("Tiny");

    private static final long AUTO_REFRESH_INTERVAL_MILLIS = 10 * 60 * 1000L;
    private static long lastAutoRefreshMillis = 0L;
    private static boolean startupHandled = false;

    @Override
    public void onInitializeClient() {
        HeightConfig.load();
        Commands.register();
        ClientTickEvents.END_CLIENT_TICK.register(Tiny::autoRefreshTick);
    }

    private static void autoRefreshTick(Minecraft client) {
        if (!startupHandled) {
            startupHandled = true;
            handleStartup(client);
        }

        if (!HeightConfig.serverMode || client.player == null) return;
        if (System.currentTimeMillis() - lastAutoRefreshMillis < AUTO_REFRESH_INTERVAL_MILLIS) return;

        lastAutoRefreshMillis = System.currentTimeMillis();
        ServerSync.refresh(client.getUser().getProfileId(), result -> {
            if (!result.success()) {
                LOGGER.warn("Tiny background refresh failed: {}", result.message());
            }
        });
    }

    private static void handleStartup(Minecraft client) {
        if (!ServerConfig.isConfigured()) return;

        if (HeightConfig.serverMode && !ServerConfig.isPremiumUuid(client.getUser().getProfileId())) {
            HeightConfig.setServerMode(false);
        }

        if (!HeightConfig.serverMode) return;

        lastAutoRefreshMillis = System.currentTimeMillis();
        ServerSync.refresh(client.getUser().getProfileId(), result -> {
            if (!result.success()) {
                LOGGER.warn("Tiny startup sync failed: {}", result.message());
            }
        });
    }
}
