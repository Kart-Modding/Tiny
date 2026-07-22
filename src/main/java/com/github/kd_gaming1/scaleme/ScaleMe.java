package com.github.kd_gaming1.scaleme;

import com.github.kd_gaming1.scaleme.command.Commands;
import com.github.kd_gaming1.scaleme.config.HeightConfig;
import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ScaleMe implements ClientModInitializer {

    public static final String MOD_ID = "scaleme";
    public static final Logger LOGGER = LoggerFactory.getLogger("Tiny");

    @Override
    public void onInitializeClient() {
        HeightConfig.load();
        Commands.register();
    }
}
