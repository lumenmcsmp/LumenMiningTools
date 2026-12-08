package dev.lumenmc.miningtools;

import dev.lumenmc.miningtools.logic.IdList;
import dev.lumenmc.miningtools.logic.Instamine;
import dev.lumenmc.miningtools.logic.Instamine.Haste;
import dev.lumenmc.miningtools.logic.Instamine.HasteMode;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class InstamineTest {
    private static Instamine.Situation s(int eff, Haste h, boolean fatigue) {
        return new Instamine.Situation(true, eff, h, fatigue, true);
    }

    private static boolean applies(HasteMode mode, int minHaste, boolean blockFatigue, Instamine.Situation s) {
        return Instamine.applies(true, 5, mode, minHaste, blockFatigue, s);
    }

    @Test void defaultsNeedEfficiency5AndHasteII() {
        assertTrue(applies(HasteMode.LEVEL, 2, true, s(5, new Haste(1, true), false)));
        assertFalse(applies(HasteMode.LEVEL, 2, true, s(4, new Haste(1, true), false)));
        assertFalse(applies(HasteMode.LEVEL, 2, true, s(5, new Haste(0, true), false)));
        assertFalse(applies(HasteMode.LEVEL, 2, true, s(5, Haste.NONE, false)));
    }

    @Test void hasteModes() {
        assertTrue(Instamine.hasteOk(HasteMode.NONE, 2, Haste.NONE));
        assertTrue(Instamine.hasteOk(HasteMode.ANY, 2, new Haste(0, false)));
        assertFalse(Instamine.hasteOk(HasteMode.ANY, 2, Haste.NONE));
        assertTrue(Instamine.hasteOk(HasteMode.LEVEL, 2, new Haste(1, false)));   // potion Haste II
        assertTrue(Instamine.hasteOk(HasteMode.BEACON_ONLY, 2, new Haste(1, true)));
        assertFalse(Instamine.hasteOk(HasteMode.BEACON_ONLY, 2, new Haste(1, false))); // potion is not a beacon
    }

    @Test void miningFatigueBlocksWhenConfigured() {
        assertFalse(applies(HasteMode.LEVEL, 2, true, s(5, new Haste(1, true), true)));
        assertTrue(applies(HasteMode.LEVEL, 2, false, s(5, new Haste(1, true), true)));
    }

    @Test void wrongToolOrBlockOrDisabled() {
        assertFalse(applies(HasteMode.NONE, 2, true, new Instamine.Situation(false, 5, Haste.NONE, false, true)));
        assertFalse(applies(HasteMode.NONE, 2, true, new Instamine.Situation(true, 5, Haste.NONE, false, false)));
        assertFalse(Instamine.applies(false, 5, HasteMode.NONE, 2, true, s(5, Haste.NONE, false)));
    }

    @Test void idListMatchesIdsTagsAndDefaultNamespace() {
        IdList l = new IdList(List.of("obsidian", "minecraft:glass", "#minecraft:logs", "  ", "#mymod:ores"));
        assertTrue(l.matches("minecraft:obsidian", t -> false));
        assertTrue(l.matches("minecraft:glass", t -> false));
        assertFalse(l.matches("minecraft:stone", t -> false));
        assertTrue(l.matches("minecraft:oak_log", t -> t.equals("minecraft:logs")));
        assertTrue(l.matches("x:y", t -> t.equals("mymod:ores")));
        assertFalse(new IdList(null).matches("minecraft:stone", t -> true));
        assertTrue(new IdList(List.of()).isEmpty());
    }

    @Test void configDefaultsAndClamp() {
        Config c = Config.parse(null);
        assertEquals(1000f, c.instamine.speedFactor);
        assertEquals(5, c.instamine.minEfficiency);
        assertEquals(HasteMode.LEVEL, c.instamine.hasteMode);
        assertEquals(List.of("minecraft:netherite_pickaxe"), c.instamine.tools);
        Config bad = Config.parse("{\"instamine\":{\"speedFactor\":-3,\"minHasteLevel\":0,\"minEfficiency\":-1,\"tools\":null}}");
        assertEquals(1f, bad.instamine.speedFactor);
        assertEquals(1, bad.instamine.minHasteLevel);
        assertEquals(0, bad.instamine.minEfficiency);
        assertNotNull(bad.instamine.tools);
        assertEquals(c.toJson(), Config.parse(c.toJson()).toJson());
    }

    @Test void malformedJsonThrows() {
        assertThrows(RuntimeException.class, () -> Config.parse("{instamine:"));
    }
}
