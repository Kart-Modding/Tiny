package com.github.kd_gaming1.tiny.server;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

public final class ServerConfig {
    private ServerConfig() {}

    public static final String URL;
    public static final String KEY;

    static {
        String url = "";
        String key = "";

        try (InputStream in = ServerConfig.class.getResourceAsStream("/tiny.server.json")) {
            if (in != null) {
                JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                url = json.has("url") ? json.get("url").getAsString() : "";
                key = json.has("key") ? json.get("key").getAsString() : "";
            }
        } catch (IOException | RuntimeException ignored) {
        }

        URL = url;
        KEY = key;
    }

    public static boolean isConfigured() {
        return !URL.isBlank() && !KEY.isBlank();
    }

    public static boolean isPremiumUuid(UUID uuid) {
        return uuid.version() == 4;
    }
}
