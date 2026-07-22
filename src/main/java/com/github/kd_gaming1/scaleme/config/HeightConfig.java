package com.github.kd_gaming1.scaleme.config;

import com.github.kd_gaming1.scaleme.ScaleMe;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class HeightConfig {
    private HeightConfig() {}

    public static final float MIN = 0.5f;
    public static final float MAX = 2.0f;
    public static final float DEFAULT_HEIGHT = 1.0f;

    public static float ownHeight = DEFAULT_HEIGHT;
    public static boolean ownDwarf = false;

    public static final Map<UUID, PlayerHeight> others = new HashMap<>();

    public static final class PlayerHeight {
        public float height = DEFAULT_HEIGHT;
        public boolean dwarf = false;
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("scaleme.json");
    }

    private static final class Data {
        float ownHeight = DEFAULT_HEIGHT;
        boolean ownDwarf = false;
        Map<String, PlayerHeight> others = new HashMap<>();
    }

    public static void load() {
        Path path = file();
        if (!Files.exists(path)) return;

        try {
            String json = Files.readString(path);
            Data data = GSON.fromJson(json, Data.class);
            if (data == null) return;

            ownHeight = clamp(data.ownHeight);
            ownDwarf = data.ownDwarf;

            others.clear();
            if (data.others != null) {
                data.others.forEach((uuidStr, value) -> {
                    try {
                        others.put(UUID.fromString(uuidStr), value);
                    } catch (IllegalArgumentException ignored) {
                    }
                });
            }
        } catch (IOException | RuntimeException e) {
            ScaleMe.LOGGER.error("Failed to load scaleme.json, using defaults: {}", e.getMessage());
        }
    }

    public static void save() {
        Data data = new Data();
        data.ownHeight = ownHeight;
        data.ownDwarf = ownDwarf;
        others.forEach((uuid, value) -> data.others.put(uuid.toString(), value));

        try {
            Files.writeString(file(), GSON.toJson(data));
        } catch (IOException e) {
            ScaleMe.LOGGER.error("Failed to save scaleme.json: {}", e.getMessage());
        }
    }

    public static void setOwnHeight(float value) {
        ownHeight = clamp(value);
        save();
    }

    public static void setOwnDwarf(boolean value) {
        ownDwarf = value;
        save();
    }

    public static float heightFor(UUID uuid) {
        PlayerHeight value = others.get(uuid);
        return value == null ? DEFAULT_HEIGHT : value.height;
    }

    public static boolean dwarfFor(UUID uuid) {
        PlayerHeight value = others.get(uuid);
        return value != null && value.dwarf;
    }

    public static void setOtherHeight(UUID uuid, float value) {
        others.computeIfAbsent(uuid, u -> new PlayerHeight()).height = clamp(value);
        save();
    }

    public static void setOtherDwarf(UUID uuid, boolean value) {
        others.computeIfAbsent(uuid, u -> new PlayerHeight()).dwarf = value;
        save();
    }

    private static float clamp(float value) {
        return Math.max(MIN, Math.min(MAX, value));
    }
}
