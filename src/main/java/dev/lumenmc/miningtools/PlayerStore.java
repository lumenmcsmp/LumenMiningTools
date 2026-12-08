package dev.lumenmc.miningtools;

import dev.lumenmc.miningtools.logic.PlayerSettings;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** The per-player hammer settings, saved in the world folder so they survive restarts. */
public final class PlayerStore {
    private PlayerSettings settings = new PlayerSettings();
    private Path file;

    public void load(Path file) {
        this.file = file;
        try {
            settings = Files.exists(file) ? PlayerSettings.fromJson(Files.readString(file)) : new PlayerSettings();
        } catch (IOException | RuntimeException e) {
            LumenMiningTools.LOGGER.error("Could not read {}, starting with empty hammer settings (a copy is kept as .broken)", file, e);
            try {
                Files.copy(file, file.resolveSibling(file.getFileName() + ".broken"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException | RuntimeException ignored) {
                // best effort
            }
            settings = new PlayerSettings();
        }
    }

    public void save() {
        if (file == null) return;
        try {
            Files.writeString(file, settings.toJson());
        } catch (IOException e) {
            LumenMiningTools.LOGGER.error("Could not save {}", file, e);
        }
    }

    public PlayerSettings.Entry entry(ServerPlayer p, Config.HammerConfig cfg) {
        PlayerSettings.Entry e = settings.get(p.getUUID().toString(), cfg.activeByDefault, cfg.defaultRadius);
        if (e.radius > cfg.maxRadius) e.radius = cfg.maxRadius;
        if (e.radius < 0) e.radius = 0;
        return e;
    }
}
