package dev.lumenmc.miningtools;

import dev.lumenmc.miningtools.logic.HammerShape;
import dev.lumenmc.miningtools.logic.HammerShape.Shape;
import dev.lumenmc.miningtools.logic.PlayerSettings;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HammerTest {
    @Test void cubeCounts() {
        assertEquals(0, HammerShape.offsets(0, Shape.CUBE, 1).size());
        assertEquals(26, HammerShape.offsets(1, Shape.CUBE, 1).size());
        assertEquals(124, HammerShape.offsets(2, Shape.CUBE, 1).size());
    }

    @Test void planeCountsAndAxis() {
        assertEquals(8, HammerShape.offsets(1, Shape.FACE_PLANE, 1).size());
        assertEquals(24, HammerShape.offsets(2, Shape.FACE_PLANE, 2).size());
        for (int axis = 0; axis < 3; axis++)
            for (int[] o : HammerShape.offsets(2, Shape.FACE_PLANE, axis)) assertEquals(0, o[axis]);
    }

    @Test void sizeAndCycle() {
        assertEquals(1, HammerShape.size(0));
        assertEquals(3, HammerShape.size(1));
        assertEquals(5, HammerShape.size(2));
        assertEquals(2, HammerShape.nextRadius(1, 2));
        assertEquals(0, HammerShape.nextRadius(2, 2));
        assertEquals(0, HammerShape.nextRadius(0, 0));
    }

    @Test void settingsRoundTripAndDefaults() {
        PlayerSettings s = new PlayerSettings();
        var e = s.get("a", false, 1);
        assertFalse(e.active);
        assertEquals(1, e.radius);
        e.active = true;
        e.radius = 2;
        PlayerSettings back = PlayerSettings.fromJson(s.toJson());
        assertTrue(back.get("a", false, 1).active);
        assertEquals(2, back.get("a", false, 1).radius);
        assertEquals(0, PlayerSettings.fromJson("").get("x", false, 0).radius);
    }

    @Test void clampRadii() {
        PlayerSettings s = new PlayerSettings();
        s.get("a", true, 4).radius = 4;
        s.get("b", true, 1).radius = -3;
        s.clampRadii(2);
        assertEquals(2, s.get("a", true, 0).radius);
        assertEquals(0, s.get("b", true, 0).radius);
    }

    @Test void hammerConfigDefaultsAndClamp() {
        Config c = Config.parse(null);
        assertTrue(c.hammer.enabled);
        assertEquals(1, c.hammer.defaultRadius);
        assertEquals(2, c.hammer.maxRadius);
        assertTrue(c.hammer.hardnessCap);
        assertEquals(java.util.List.of("minecraft:netherite_pickaxe", "minecraft:netherite_shovel"), c.hammer.tools);
        Config bad = Config.parse("{\"hammer\":{\"maxRadius\":99,\"defaultRadius\":50,\"minHasteLevel\":0,\"shape\":null}}");
        assertEquals(3, bad.hammer.maxRadius);
        assertEquals(3, bad.hammer.defaultRadius);
        assertEquals(3, Config.parse("{\"hammer\":{\"maxRadius\":4}}").hammer.maxRadius, "an old config with 4 is cut to 3");
        assertEquals(1, bad.hammer.minHasteLevel);
        assertEquals(Shape.CUBE, bad.hammer.shape);
        assertEquals(c.toJson(), Config.parse(c.toJson()).toJson());
    }
}
