package com.github.kd_gaming1.tiny.command;

import com.github.kd_gaming1.tiny.Tiny;
import com.github.kd_gaming1.tiny.config.HeightConfig;
import com.github.kd_gaming1.tiny.gui.HeightScreen;
import com.github.kd_gaming1.tiny.server.ServerConfig;
import com.github.kd_gaming1.tiny.server.ServerSync;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;

public class Commands {
    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> dispatcher.register(literal("tiny")
                .executes(Commands::executeOpenConfig)
                .then(literal("config")
                        .executes(Commands::executeOpenConfig))
                .then(literal("connect")
                        .executes(ctx -> executeSetServerMode(ctx, true)))
                .then(literal("disconnect")
                        .executes(ctx -> executeSetServerMode(ctx, false)))
                .then(literal("fetch")
                        .executes(Commands::executeFetch))
                .then(literal("height")
                        .then(argument("value", FloatArgumentType.floatArg(HeightConfig.MIN, HeightConfig.MAX))
                                .executes(ctx -> executeSetHeight(ctx, FloatArgumentType.getFloat(ctx, "value"), null))
                                .then(argument("player", StringArgumentType.word())
                                        .executes(ctx -> executeSetHeight(ctx, FloatArgumentType.getFloat(ctx, "value"), StringArgumentType.getString(ctx, "player"))))))
                .then(literal("dwarf")
                        .then(argument("value", BoolArgumentType.bool())
                                .executes(ctx -> executeSetDwarf(ctx, BoolArgumentType.getBool(ctx, "value"), null))
                                .then(argument("player", StringArgumentType.word())
                                        .executes(ctx -> executeSetDwarf(ctx, BoolArgumentType.getBool(ctx, "value"), StringArgumentType.getString(ctx, "player"))))))
        ));
    }

    private static int executeOpenConfig(CommandContext<FabricClientCommandSource> ctx) {
        Minecraft client = Minecraft.getInstance();

        if (client.player == null) {
            sendError(ctx, "You must be in-game to open the config menu.");
            return 0;
        }

        client.schedule(() -> {
            try {
                client.gui.setScreen(new HeightScreen(client.gui.screen()));
            } catch (IllegalStateException | NullPointerException e) {
                Tiny.LOGGER.error("Failed to open config menu: {}", e.getMessage());
            }
        });

        ctx.getSource().sendFeedback(Component.literal("§a[Tiny] Opening configuration menu..."));
        return 1;
    }

    private static int executeSetServerMode(CommandContext<FabricClientCommandSource> ctx, boolean connect) {
        Minecraft client = Minecraft.getInstance();

        if (client.player == null) {
            sendError(ctx, "You must be in-game to do that.");
            return 0;
        }

        if (connect) {
            if (!ServerConfig.isConfigured()) {
                sendError(ctx, "No shared server is configured for this build.");
                return 0;
            }
            if (!ServerConfig.isPremiumUuid(client.getUser().getProfileId())) {
                sendError(ctx, "A premium Minecraft account is required to use the shared server.");
                return 0;
            }
        }

        HeightConfig.setServerMode(connect);
        ctx.getSource().sendFeedback(Component.literal("§a[Tiny] " + (connect ? "Connected to" : "Disconnected from") + " the shared server."));
        return 1;
    }

    private static int executeFetch(CommandContext<FabricClientCommandSource> ctx) {
        Minecraft client = Minecraft.getInstance();

        if (client.player == null) {
            sendError(ctx, "You must be in-game to do that.");
            return 0;
        }

        if (!HeightConfig.serverMode) {
            sendError(ctx, "Not connected to the shared server. Use /tiny connect first.");
            return 0;
        }

        ServerSync.refresh(client.getUser().getProfileId(), () -> client.schedule(() -> {
            var current = Minecraft.getInstance().player;
            if (current != null) {
                current.sendSystemMessage(Component.literal("§e[Tiny] Still loading data, this might take a moment..."));
            }
        }), result -> client.schedule(() -> {
            var current = Minecraft.getInstance().player;
            if (current != null) {
                current.sendSystemMessage(Component.literal((result.success() ? "§a[Tiny] " : "§c[Tiny] ") + result.message()));
            }
        }));

        return 1;
    }

    private static int executeSetHeight(CommandContext<FabricClientCommandSource> ctx, float value, String targetName) {
        Minecraft client = Minecraft.getInstance();

        if (client.player == null) {
            sendError(ctx, "You must be in-game to do that.");
            return 0;
        }

        if (targetName == null) {
            HeightConfig.setOwnHeight(value);
            pushOwnStateIfConnected(client);
            ctx.getSource().sendFeedback(Component.literal("§a[Tiny] Set your height to " + String.format("%.2fx", value)));
            return 1;
        }

        if (HeightConfig.serverMode) {
            sendError(ctx, "Connected to the shared server, you can't change other players' height. Use /tiny fetch instead.");
            return 0;
        }

        PlayerInfo target = findOnlinePlayer(client, targetName);
        if (target == null) {
            sendError(ctx, "Player '" + targetName + "' is not online.");
            return 0;
        }

        HeightConfig.setOtherHeight(target.getProfile().id(), value);
        ctx.getSource().sendFeedback(Component.literal("§a[Tiny] Set " + target.getProfile().name() + "'s height to " + String.format("%.2fx", value)));
        return 1;
    }

    private static int executeSetDwarf(CommandContext<FabricClientCommandSource> ctx, boolean value, String targetName) {
        Minecraft client = Minecraft.getInstance();

        if (client.player == null) {
            sendError(ctx, "You must be in-game to do that.");
            return 0;
        }

        if (targetName == null) {
            HeightConfig.setOwnDwarf(value);
            pushOwnStateIfConnected(client);
            ctx.getSource().sendFeedback(Component.literal("§a[Tiny] Set your dwarf mode to " + value));
            return 1;
        }

        if (HeightConfig.serverMode) {
            sendError(ctx, "Connected to the shared server, you can't change other players' dwarf mode. Use /tiny fetch instead.");
            return 0;
        }

        PlayerInfo target = findOnlinePlayer(client, targetName);
        if (target == null) {
            sendError(ctx, "Player '" + targetName + "' is not online.");
            return 0;
        }

        HeightConfig.setOtherDwarf(target.getProfile().id(), value);
        ctx.getSource().sendFeedback(Component.literal("§a[Tiny] Set " + target.getProfile().name() + "'s dwarf mode to " + value));
        return 1;
    }

    private static void pushOwnStateIfConnected(Minecraft client) {
        if (HeightConfig.serverMode) {
            ServerSync.pushOwnHeight(client.getUser().getProfileId(), HeightConfig.ownHeight, HeightConfig.ownDwarf, false);
        }
    }

    private static PlayerInfo findOnlinePlayer(Minecraft client, String name) {
        if (client.getConnection() == null) return null;
        return client.getConnection().getOnlinePlayers().stream()
                .filter(info -> info.getProfile().name().equalsIgnoreCase(name))
                .findFirst()
                .orElse(null);
    }

    private static void sendError(CommandContext<FabricClientCommandSource> ctx, String message) {
        ctx.getSource().sendError(Component.literal("§c[Tiny] " + message));
    }
}
