package dev.lumenmc.miningtools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class LegacyMigrationTest {
    @Test void copiesOldFileOnceAndKeepsIt(@TempDir Path dir) throws Exception {
        Path old = dir.resolve("miningtools.json");
        Path neu = dir.resolve("config/lumenminingtools.json");
        Files.writeString(old, "{\"hammer\":{\"maxRadius\":3}}");
        assertTrue(LegacyMigration.copyOnce(old, neu));
        assertEquals("{\"hammer\":{\"maxRadius\":3}}", Files.readString(neu));
        assertTrue(Files.exists(old));
        Files.writeString(old, "changed");
        assertFalse(LegacyMigration.copyOnce(old, neu));
        assertEquals("{\"hammer\":{\"maxRadius\":3}}", Files.readString(neu));
    }

    @Test void doesNotOverwriteNewFile(@TempDir Path dir) throws Exception {
        Path old = dir.resolve("a.json");
        Path neu = dir.resolve("b.json");
        Files.writeString(old, "old");
        Files.writeString(neu, "new");
        assertFalse(LegacyMigration.copyOnce(old, neu));
        assertEquals("new", Files.readString(neu));
    }

    @Test void nothingToDoWithoutOldFile(@TempDir Path dir) throws Exception {
        assertFalse(LegacyMigration.copyOnce(dir.resolve("none.json"), dir.resolve("b.json")));
        assertFalse(Files.exists(dir.resolve("b.json")));
    }
}
