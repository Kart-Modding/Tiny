package com.github.kd_gaming1.scaleme.command;

import com.github.kd_gaming1.scaleme.ScaleMe;
import com.github.kd_gaming1.scaleme.gui.HeightScreen;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

import com.mojang.brigadier.context.CommandContext;

public class Commands {
    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> dispatcher.register(literal("scaleme")
                .executes(Commands::executeOpenConfig)
                .then(literal("config")
                        .executes(Commands::executeOpenConfig))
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
                ScaleMe.LOGGER.error("Failed to open config menu: {}", e.getMessage());
            }
        });

        ctx.getSource().sendFeedback(Component.literal("§a[Tiny] Opening configuration menu..."));
        return 1;
    }

    private static void sendError(CommandContext<FabricClientCommandSource> ctx, String message) {
        ctx.getSource().sendError(Component.literal("§c[Tiny] " + message));
    }
}
