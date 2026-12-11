package dev.lumenmc.miningtools;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.lumenmc.miningtools.logic.HammerShape;
import dev.lumenmc.miningtools.logic.HammerShape.Shape;
import dev.lumenmc.miningtools.logic.Instamine.HasteMode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Server settings at config/lumenminingtools.json. Clients never need this mod. */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public InstamineConfig instamine = new InstamineConfig();
    public HammerConfig hammer = new HammerConfig();
    public RenewableConfig renewable = new RenewableConfig();

    /** Renewable deepslate (ported from nicguzzo/deepslateinstamine, Apache-2.0). */
    public static final class RenewableConfig {
        /** Master switch. */
        public boolean enabled = true;
        /** Only below this Y level. */
        public int belowY = 11;
        /** Lava flowing down into water makes deepslate (instead of cobblestone/stone). */
        public boolean deepslateFromFlow = true;
        /** Lava next to water makes cobbled deepslate (flowing) or obsidian (source), instead of cobblestone. */
        public boolean cobbledDeepslate = true;
        /** Lava on soul soil next to blue ice makes calcite. */
        public boolean calcite = true;
    }

    public static final class InstamineConfig {
        /** Master switch for the instamine module. */
        public boolean enabled = true;
        /** The mining speed is multiplied by this; anything big enough makes the block break on the click. */
        public float speedFactor = 1000f;
        /** Items (ids or #tags) in the main hand that can instamine. */
        public List<String> tools = new ArrayList<>(List.of("minecraft:netherite_pickaxe"));
        /** Blocks (ids or #tags) that break instantly. */
        public List<String> blocks = new ArrayList<>(List.of(
                "minecraft:deepslate", "minecraft:cobblestone", "minecraft:end_stone",
                "minecraft:glass", "minecraft:glass_pane", "minecraft:obsidian",
                "minecraft:nether_bricks", "minecraft:nether_brick_fence", "minecraft:nether_brick_stairs",
                "minecraft:nether_brick_wall"));
        /** The tool needs at least this Efficiency level. */
        public int minEfficiency = 5;
        /** NONE, ANY, LEVEL or BEACON_ONLY. */
        public HasteMode hasteMode = HasteMode.LEVEL;
        /** Haste level needed by LEVEL and BEACON_ONLY (2 = Haste II). */
        public int minHasteLevel = 2;
        /** No instamine while the player has Mining Fatigue. */
        public boolean blockOnMiningFatigue = true;
    }

    public enum Durability {
        /** Every block the hammer breaks costs durability, like mining it by hand. */
        PER_BLOCK,
        /** Only the block you mined costs durability; the extra ones are free. */
        PER_SWING
    }

    public static final class HammerConfig {
        /** Master switch for the hammer module. */
        public boolean enabled = true;
        /** Items (ids or #tags) in the main hand that can hammer. */
        public List<String> tools = new ArrayList<>(List.of("minecraft:netherite_pickaxe", "minecraft:netherite_shovel"));
        public int minEfficiency = 5;
        /** NONE, ANY, LEVEL or BEACON_ONLY. */
        public HasteMode hasteMode = HasteMode.LEVEL;
        public int minHasteLevel = 2;
        public boolean blockOnMiningFatigue = true;
        /** New players start with the hammer on (they can still turn it off with /lumenhammer). */
        public boolean activeByDefault = false;
        /** Radius new players start with: 0 = 1x1x1, 1 = 3x3x3, 2 = 5x5x5. */
        public int defaultRadius = 1;
        /** Biggest radius a player can pick (up to 3 = 7x7x7). */
        public int maxRadius = 2;
        /** CUBE, or FACE_PLANE (a flat square on the face you mine). */
        public Shape shape = Shape.CUBE;
        /** Extra blocks must not be harder to mine than the one you mined (keeps obsidian safe next to stone). */
        public boolean hardnessCap = true;
        /** Only break extra blocks that the tool is the right tool for (off: break everything in the radius). */
        public boolean onlyEffectiveBlocks = false;
        /** Never break chests, furnaces and other blocks with an inventory or data. */
        public boolean skipBlockEntities = true;
        /** PER_BLOCK or PER_SWING. */
        public Durability durability = Durability.PER_BLOCK;
        /** Drops from the extra blocks go straight to the player instead of staying where the block was. */
        public boolean dropsToPlayer = false;
        /** Portal particles show which blocks the next swing breaks. */
        public boolean preview = true;
        /** Right-clicking with the tool changes the size. */
        public boolean cycleOnRightClick = true;
        /** ...but only while sneaking. */
        public boolean cycleRequiresSneak = false;
        /** Blocks (ids or #tags) the hammer never breaks. */
        public List<String> unbreakable = new ArrayList<>(List.of(
                "minecraft:bedrock", "minecraft:barrier", "minecraft:command_block", "minecraft:chain_command_block",
                "minecraft:repeating_command_block", "minecraft:structure_block", "minecraft:structure_void",
                "minecraft:jigsaw", "minecraft:end_portal", "minecraft:end_portal_frame", "minecraft:end_gateway",
                "minecraft:light", "minecraft:moving_piston", "minecraft:reinforced_deepslate"));
    }

    /** Fixes impossible values. Returns true if anything changed. */
    public boolean clamp() {
        boolean changed = false;
        if (instamine == null) { instamine = new InstamineConfig(); changed = true; }
        InstamineConfig i = instamine;
        if (i.tools == null) { i.tools = new ArrayList<>(); changed = true; }
        if (i.blocks == null) { i.blocks = new ArrayList<>(); changed = true; }
        if (i.hasteMode == null) { i.hasteMode = HasteMode.LEVEL; changed = true; }
        if (!(i.speedFactor >= 1f)) { i.speedFactor = 1f; changed = true; }
        if (i.speedFactor > 100000f) { i.speedFactor = 100000f; changed = true; }
        if (i.minEfficiency < 0) { i.minEfficiency = 0; changed = true; }
        if (i.minHasteLevel < 1) { i.minHasteLevel = 1; changed = true; }
        if (i.minHasteLevel > 10) { i.minHasteLevel = 10; changed = true; }
        if (renewable == null) { renewable = new RenewableConfig(); changed = true; }
        if (hammer == null) { hammer = new HammerConfig(); changed = true; }
        HammerConfig h = hammer;
        if (h.tools == null) { h.tools = new ArrayList<>(); changed = true; }
        if (h.unbreakable == null) { h.unbreakable = new ArrayList<>(); changed = true; }
        if (h.hasteMode == null) { h.hasteMode = HasteMode.LEVEL; changed = true; }
        if (h.shape == null) { h.shape = Shape.CUBE; changed = true; }
        if (h.durability == null) { h.durability = Durability.PER_BLOCK; changed = true; }
        if (h.minEfficiency < 0) { h.minEfficiency = 0; changed = true; }
        if (h.minHasteLevel < 1) { h.minHasteLevel = 1; changed = true; }
        if (h.minHasteLevel > 10) { h.minHasteLevel = 10; changed = true; }
        if (h.maxRadius < 0) { h.maxRadius = 0; changed = true; }
        if (h.maxRadius > HammerShape.MAX_RADIUS) { h.maxRadius = HammerShape.MAX_RADIUS; changed = true; }
        if (h.defaultRadius < 0) { h.defaultRadius = 0; changed = true; }
        if (h.defaultRadius > h.maxRadius) { h.defaultRadius = h.maxRadius; changed = true; }
        return changed;
    }

    /** Parses JSON; null or blank gives defaults. Throws on malformed JSON. */
    public static Config parse(String json) {
        Config c = json == null || json.isBlank() ? null : GSON.fromJson(json, Config.class);
        if (c == null) c = new Config();
        c.clamp();
        return c;
    }

    public String toJson() {
        return GSON.toJson(this);
    }

    /** Reads the file (creating it with defaults if missing). On bad JSON keeps {@code fallback} and leaves the file alone. */
    public static Config load(Path file, Config fallback) {
        try {
            if (Files.exists(file)) {
                Config c = parse(Files.readString(file));
                Files.writeString(file, c.toJson()); // adds options new in this version
                return c;
            }
            Config c = new Config();
            Files.createDirectories(file.getParent());
            Files.writeString(file, c.toJson());
            return c;
        } catch (IOException | RuntimeException e) {
            LumenMiningTools.LOGGER.error("Could not read {}, keeping the previous settings and NOT rewriting the file", file, e);
            return fallback;
        }
    }
}
