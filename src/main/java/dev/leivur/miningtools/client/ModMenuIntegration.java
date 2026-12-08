package dev.leivur.miningtools.client;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.leivur.miningtools.client.gui.SettingsScreen;
import net.fabricmc.loader.api.FabricLoader;

/** Only loaded when Mod Menu is installed. The screen needs LeivurUI, so without it there is no config button. */
public class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        if (!FabricLoader.getInstance().isModLoaded("leivurui")) return parent -> null;
        return SettingsScreen::create;
    }
}
