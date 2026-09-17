package com.github.kd_gaming1.tiny.server;

import com.github.kd_gaming1.tiny.Tiny;
import com.github.kd_gaming1.tiny.config.HeightConfig;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public final class ServerSync {
    private ServerSync() {}

    private static final long COOLDOWN_MILLIS = 30_000L;
    private static final long SLOW_WARNING_MILLIS = 5_000L;
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
    private static final Gson GSON = new Gson();

    private static volatile long lastRefreshMillis = 0L;

    public static long refreshCooldownRemaining() {
        return Math.max(0L, COOLDOWN_MILLIS - (System.currentTimeMillis() - lastRefreshMillis));
    }

    public static void refresh(UUID requester, Runnable onSlow, Consumer<RefreshResult> callback) {
        AtomicBoolean completed = new AtomicBoolean(false);
        if (onSlow != null) {
            CompletableFuture.delayedExecutor(SLOW_WARNING_MILLIS, TimeUnit.MILLISECONDS).execute(() -> {
                if (!completed.get()) onSlow.run();
            });
        }
        refresh(requester, result -> {
            completed.set(true);
            callback.accept(result);
        });
    }

    public static void refresh(UUID requester, Consumer<RefreshResult> callback) {
        if (!ServerConfig.isConfigured()) {
            callback.accept(RefreshResult.failure("Server not configured"));
            return;
        }

        if (!ServerConfig.isPremiumUuid(requester)) {
            callback.accept(RefreshResult.failure("Premium Minecraft account required"));
            return;
        }

        if (refreshCooldownRemaining() > 0) {
            callback.accept(RefreshResult.failure("Rate limited, try again later"));
            return;
        }

        lastRefreshMillis = System.currentTimeMillis();

        String uri = ServerConfig.URL + "?key=" + encode(ServerConfig.KEY)
                + "&action=get&requester=" + encode(requester.toString());

        Tiny.LOGGER.info("Tiny server refresh request: requester={}", requester);

        HttpRequest request = HttpRequest.newBuilder(URI.create(uri))
                .timeout(Duration.ofSeconds(25))
                .GET()
                .build();

        CLIENT.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenAccept(response -> applyRefreshResponse(response, requester, callback))
                .exceptionally(e -> {
                    Tiny.LOGGER.error("Tiny server refresh failed: {}", e.getMessage());
                    callback.accept(RefreshResult.failure(e.getMessage()));
                    return null;
                });
    }

    private static void applyRefreshResponse(HttpResponse<String> response, UUID requester, Consumer<RefreshResult> callback) {
        if (response.statusCode() >= 300 && response.statusCode() < 400) {
            callback.accept(RefreshResult.failure("Web app isn't publicly accessible, deployment access must be set to Anyone"));
            return;
        }
        if (response.statusCode() != 200) {
            callback.accept(RefreshResult.failure("Server returned HTTP " + response.statusCode()));
            return;
        }

        String body = response.body();
        Tiny.LOGGER.info("Tiny server refresh response: HTTP {} body={}", response.statusCode(), body.length() > 500 ? body.substring(0, 500) : body);

        try {
            JsonObject json = JsonParser.parseString(body).getAsJsonObject();
            if (!json.has("success") || !json.get("success").getAsBoolean()) {
                String error = json.has("error") ? json.get("error").getAsString() : "Unknown error";
                String debug = json.has("debug") ? " (" + json.get("debug").getAsString() + ")" : "";
                callback.accept(RefreshResult.failure(error + debug));
                return;
            }

            Set<UUID> online = onlinePlayerUuids();

            int count = 0;
            JsonArray players = json.getAsJsonArray("players");
            for (JsonElement element : players) {
                JsonObject player = element.getAsJsonObject();
                try {
                    UUID uuid = UUID.fromString(player.get("uuid").getAsString());
                    if (!uuid.equals(requester) && !online.contains(uuid)) continue;

                    float scale = player.get("scale").getAsFloat();
                    boolean dwarf = player.get("dwarf").getAsBoolean();
                    if (uuid.equals(requester)) {
                        HeightConfig.applyRemoteOwn(scale, dwarf);
                    } else {
                        HeightConfig.applyRemote(uuid, scale, dwarf);
                    }
                    count++;
                } catch (IllegalArgumentException | UnsupportedOperationException | NullPointerException ignored) {
                }
            }
            HeightConfig.save();
            callback.accept(RefreshResult.success(count));
        } catch (RuntimeException e) {
            Tiny.LOGGER.error("Tiny server returned a non-JSON response: {}", body.length() > 300 ? body.substring(0, 300) : body);
            callback.accept(RefreshResult.failure("Server returned an unexpected response, check the game log"));
        }
    }

    public static void pushOwnHeight(UUID uuid, float scale, boolean dwarf, boolean force) {
        if (!ServerConfig.isConfigured() || !ServerConfig.isPremiumUuid(uuid)) return;

        JsonObject payload = new JsonObject();
        payload.addProperty("key", ServerConfig.KEY);
        payload.addProperty("action", "set");
        payload.addProperty("uuid", uuid.toString());
        payload.addProperty("scale", scale);
        payload.addProperty("dwarf", dwarf);
        payload.addProperty("force", force);

        Tiny.LOGGER.info("Tiny server push request: uuid={} scale={} dwarf={} force={}", uuid, scale, dwarf, force);

        HttpRequest request = HttpRequest.newBuilder(URI.create(ServerConfig.URL))
                .timeout(Duration.ofSeconds(25))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(payload)))
                .build();

        CLIENT.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenAccept(response -> {
                    String body = response.body();
                    Tiny.LOGGER.info("Tiny server push response: HTTP {} body={}", response.statusCode(), body.length() > 500 ? body.substring(0, 500) : body);
                })
                .exceptionally(e -> {
                    Tiny.LOGGER.error("Tiny server push failed: {}", e.getMessage());
                    return null;
                });
    }

    private static Set<UUID> onlinePlayerUuids() {
        var connection = Minecraft.getInstance().getConnection();
        if (connection == null) return Set.of();
        return connection.getOnlinePlayers().stream()
                .map(info -> info.getProfile().id())
                .collect(Collectors.toSet());
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    public record RefreshResult(boolean success, String message, int playerCount) {
        static RefreshResult success(int count) {
            return new RefreshResult(true, "Synced " + count + " players", count);
        }

        static RefreshResult failure(String message) {
            return new RefreshResult(false, message, 0);
        }
    }
}
