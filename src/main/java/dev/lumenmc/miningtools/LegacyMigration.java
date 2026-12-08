package dev.lumenmc.miningtools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** One-time copy of files from the old MiningTools name. The old file is never deleted. */
public final class LegacyMigration {
    private LegacyMigration() {
    }

    /** Copies {@code oldFile} to {@code newFile} if the old one exists and the new one does not. Returns true if it copied. */
    public static boolean copyOnce(Path oldFile, Path newFile) throws IOException {
        if (Files.exists(newFile) || !Files.isRegularFile(oldFile)) return false;
        Files.createDirectories(newFile.toAbsolutePath().getParent());
        Files.copy(oldFile, newFile);
        return true;
    }

    /** Same as {@link #copyOnce} but logs instead of throwing. */
    public static void tryCopy(Path oldFile, Path newFile) {
        try {
            if (copyOnce(oldFile, newFile)) LumenMiningTools.LOGGER.info("Migrated {} to {} (the old file is kept)", oldFile, newFile);
        } catch (IOException e) {
            LumenMiningTools.LOGGER.error("Could not migrate {} to {}", oldFile, newFile, e);
        }
    }
}
