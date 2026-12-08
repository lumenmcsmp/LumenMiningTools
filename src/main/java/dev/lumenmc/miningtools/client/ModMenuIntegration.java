package dev.lumenmc.miningtools.client;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.lumenmc.miningtools.client.gui.SettingsScreen;
import net.fabricmc.loader.api.FabricLoader;

/** Only loaded when Mod Menu is installed. The screen needs LumenUI, so without it there is no config button. */
public class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        if (!FabricLoader.getInstance().isModLoaded("lumenui")) return parent -> null;
        return SettingsScreen::create;
    }
}
