package com.github.kd_gaming1.tiny;

import com.github.kd_gaming1.tiny.gui.HeightScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

public class TinyModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return HeightScreen::new;
    }
}
