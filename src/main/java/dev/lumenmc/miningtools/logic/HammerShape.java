package dev.lumenmc.miningtools.logic;

import java.util.ArrayList;
import java.util.List;

/** The offsets a hammer breaks around the block you mined. No Minecraft types, so it is unit-tested. */
public final class HammerShape {
    private HammerShape() {
    }

    public enum Shape {
        /** A cube of (2r+1)^3. */
        CUBE,
        /** A flat square of (2r+1)^2 on the face you are mining (the one you hit), like a classic hammer. */
        FACE_PLANE
    }

    /** @param axis the axis of the mined face: 0 = X, 1 = Y, 2 = Z (only used by FACE_PLANE) */
    public static List<int[]> offsets(int radius, Shape shape, int axis) {
        List<int[]> out = new ArrayList<>();
        if (radius <= 0) return out;
        for (int dx = -radius; dx <= radius; dx++)
            for (int dy = -radius; dy <= radius; dy++)
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    if (shape == Shape.FACE_PLANE) {
                        if (axis == 0 && dx != 0) continue;
                        if (axis == 1 && dy != 0) continue;
                        if (axis == 2 && dz != 0) continue;
                    }
                    out.add(new int[]{dx, dy, dz});
                }
        return out;
    }

    /** 0 -> 1x1x1, 1 -> 3x3x3, 2 -> 5x5x5 */
    public static int size(int radius) {
        return 2 * radius + 1;
    }

    /** Hard cap for every radius setting: 3 = 7x7x7. */
    public static final int MAX_RADIUS = 3;

    /** Next radius when cycling: 0, 1, ... maxRadius, then back to 0. */
    public static int nextRadius(int radius, int maxRadius) {
        return radius >= maxRadius ? 0 : radius + 1;
    }
}
