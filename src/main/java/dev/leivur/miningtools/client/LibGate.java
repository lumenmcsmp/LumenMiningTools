package dev.leivur.miningtools.client;

import dev.leivur.miningtools.client.gui.SettingsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Only called when LeivurUI is installed. Touching the LeivurUI-based screen straight from another class makes the
 * JVM verifier load it while linking that class, which crashes without the library.
 */
final class LibGate {
    private LibGate() {
    }

    static void open(Minecraft client, Screen from) {
        client.setScreenAndShow(SettingsScreen.create(from));
    }
}
