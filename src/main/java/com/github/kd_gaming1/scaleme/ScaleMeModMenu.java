package com.github.kd_gaming1.scaleme;

import com.github.kd_gaming1.scaleme.gui.HeightScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

public class ScaleMeModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return HeightScreen::new;
    }
}
