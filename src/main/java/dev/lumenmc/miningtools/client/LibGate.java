package dev.lumenmc.miningtools.client;

import dev.lumenmc.miningtools.client.gui.SettingsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Only called when LumenUI is installed. Touching the LumenUI-based screen straight from another class makes the
 * JVM verifier load it while linking that class, which crashes without the library.
 */
final class LibGate {
    private LibGate() {
    }

    static void open(Minecraft client, Screen from) {
        client.setScreenAndShow(SettingsScreen.create(from));
    }
}
