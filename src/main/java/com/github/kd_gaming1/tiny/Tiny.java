package com.github.kd_gaming1.tiny;

import com.github.kd_gaming1.tiny.command.Commands;
import com.github.kd_gaming1.tiny.config.HeightConfig;
import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Tiny implements ClientModInitializer {

    public static final String MOD_ID = "tiny";
    public static final Logger LOGGER = LoggerFactory.getLogger("Tiny");

    @Override
    public void onInitializeClient() {
        HeightConfig.load();
        Commands.register();
    }
}
