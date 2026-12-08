package dev.lumenmc.miningtools.logic;

/** The instamine decision, with no Minecraft types. */
public final class Instamine {
    private Instamine() {
    }

    public enum HasteMode {
        /** No haste needed. */
        NONE,
        /** Any haste level. */
        ANY,
        /** Haste at {@code minHasteLevel} or more (1 = Haste I, 2 = Haste II). */
        LEVEL,
        /** Like LEVEL, but only the effect a beacon or conduit gives (the "ambient" flag), not potions. */
        BEACON_ONLY
    }

    /** @param amplifier 0 for Haste I, 1 for Haste II; -1 when the player has no haste */
    public record Haste(int amplifier, boolean ambient) {
        public static final Haste NONE = new Haste(-1, false);
    }

    public static boolean hasteOk(HasteMode mode, int minHasteLevel, Haste haste) {
        return switch (mode) {
            case NONE -> true;
            case ANY -> haste.amplifier() >= 0;
            case LEVEL -> haste.amplifier() + 1 >= minHasteLevel;
            case BEACON_ONLY -> haste.ambient() && haste.amplifier() + 1 >= minHasteLevel;
        };
    }

    /** Everything about the player, tool and block that the rules look at. */
    public record Situation(boolean toolMatches, int efficiency, Haste haste, boolean miningFatigue, boolean blockMatches) {
    }

    public static boolean applies(boolean enabled, int minEfficiency, HasteMode mode, int minHasteLevel,
                                  boolean blockOnFatigue, Situation s) {
        if (!enabled || !s.toolMatches() || !s.blockMatches()) return false;
        if (s.efficiency() < minEfficiency) return false;
        if (blockOnFatigue && s.miningFatigue()) return false;
        return hasteOk(mode, minHasteLevel, s.haste());
    }
}
