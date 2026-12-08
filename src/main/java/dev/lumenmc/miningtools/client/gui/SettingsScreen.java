package dev.lumenmc.miningtools.client.gui;

import dev.lumenmc.miningtools.logic.HammerShape;
import dev.lumenmc.miningtools.Config;
import dev.lumenmc.miningtools.client.ClientBridge;
import dev.lumenmc.miningtools.logic.HammerShape.Shape;
import dev.lumenmc.miningtools.logic.Instamine.HasteMode;
import dev.lumenmc.miningtools.net.StateInfo;
import dev.lumenmc.ui.config.ConfigBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Hammer for everyone; server settings for operators. Built with LumenUI (see LibGate). */
public final class SettingsScreen {
    private SettingsScreen() {
    }

    private static Component t(String key) {
        return Component.translatable("lumenminingtools.options." + key);
    }

    public static Screen create(Screen parent) {
        StateInfo info = ClientBridge.info();
        ConfigBuilder b = ConfigBuilder.create(Component.translatable("lumenminingtools.options.title"));
        if (info == null) {
            b.section("lumenminingtools.options.no_server").action(t("no_server_note"), () -> { });
            return b.build(parent);
        }

        boolean[] active = {info.active()};
        int[] radius = {info.radius()};
        if (info.hammerEnabled()) {
            b.section("lumenminingtools.options.hammer")
                    .toggle(t("active"), () -> active[0], v -> active[0] = v, false).tooltip(t("active_tip"));
            List<Integer> radii = new ArrayList<>();
            for (int r = 0; r <= Math.min(info.maxRadius(), HammerShape.MAX_RADIUS); r++) radii.add(r);
            b.choice(t("size"), radii, () -> radius[0], v -> radius[0] = v, 1, r -> Component.literal(size(r)))
                    .tooltip(t("size_tip"));
        }

        Config edit = null;
        if (info.op() && !info.configJson().isEmpty()) {
            try {
                edit = Config.parse(info.configJson());
            } catch (RuntimeException ignored) {
            }
        }
        if (edit != null) {
            Config c = edit;
            Function<HasteMode, Component> haste = m -> Component.translatable("lumenminingtools.haste." + m.name().toLowerCase());
            List<HasteMode> hasteModes = List.of(HasteMode.values());
            b.section("lumenminingtools.options.instamine")
                    .toggle(t("enabled"), () -> c.instamine.enabled, v -> c.instamine.enabled = v, true)
                    .decimal(t("speed_factor"), () -> c.instamine.speedFactor, v -> c.instamine.speedFactor = (float) v, 1000, 1, 100000)
                    .tooltip(t("speed_factor_tip"))
                    .integer(t("min_efficiency"), () -> c.instamine.minEfficiency, v -> c.instamine.minEfficiency = v, 5, 0, 10)
                    .choice(t("haste_mode"), hasteModes, () -> c.instamine.hasteMode, v -> c.instamine.hasteMode = v, HasteMode.LEVEL, haste)
                    .tooltip(t("haste_mode_tip"))
                    .integer(t("min_haste"), () -> c.instamine.minHasteLevel, v -> c.instamine.minHasteLevel = v, 2, 1, 10)
                    .toggle(t("fatigue"), () -> c.instamine.blockOnMiningFatigue, v -> c.instamine.blockOnMiningFatigue = v, true)
                    .section("lumenminingtools.options.hammer_server")
                    .toggle(t("enabled"), () -> c.hammer.enabled, v -> c.hammer.enabled = v, true)
                    .integer(t("max_radius"), () -> c.hammer.maxRadius, v -> c.hammer.maxRadius = v, 2, 0, HammerShape.MAX_RADIUS)
                    .tooltip(t("max_radius_tip"))
                    .integer(t("min_efficiency"), () -> c.hammer.minEfficiency, v -> c.hammer.minEfficiency = v, 5, 0, 10)
                    .choice(t("haste_mode"), hasteModes, () -> c.hammer.hasteMode, v -> c.hammer.hasteMode = v, HasteMode.LEVEL, haste)
                    .integer(t("min_haste"), () -> c.hammer.minHasteLevel, v -> c.hammer.minHasteLevel = v, 2, 1, 10)
                    .choice(t("shape"), List.of(Shape.values()), () -> c.hammer.shape, v -> c.hammer.shape = v, Shape.CUBE,
                            s -> Component.translatable("lumenminingtools.shape." + s.name().toLowerCase()))
                    .toggle(t("hardness_cap"), () -> c.hammer.hardnessCap, v -> c.hammer.hardnessCap = v, true).tooltip(t("hardness_cap_tip"))
                    .toggle(t("only_effective"), () -> c.hammer.onlyEffectiveBlocks, v -> c.hammer.onlyEffectiveBlocks = v, true).tooltip(t("only_effective_tip"))
                    .toggle(t("skip_block_entities"), () -> c.hammer.skipBlockEntities, v -> c.hammer.skipBlockEntities = v, true)
                    .choice(t("durability"), List.of(Config.Durability.values()), () -> c.hammer.durability, v -> c.hammer.durability = v, Config.Durability.PER_BLOCK,
                            d -> Component.translatable("lumenminingtools.durability." + d.name().toLowerCase()))
                    .toggle(t("drops_to_player"), () -> c.hammer.dropsToPlayer, v -> c.hammer.dropsToPlayer = v, false)
                    .toggle(t("preview"), () -> c.hammer.preview, v -> c.hammer.preview = v, true)
                    .toggle(t("cycle_on_right_click"), () -> c.hammer.cycleOnRightClick, v -> c.hammer.cycleOnRightClick = v, true)
                    .toggle(t("active_by_default"), () -> c.hammer.activeByDefault, v -> c.hammer.activeByDefault = v, false)
                    .section("lumenminingtools.options.renewable")
                    .toggle(t("enabled"), () -> c.renewable.enabled, v -> c.renewable.enabled = v, true)
                    .integer(t("below_y"), () -> c.renewable.belowY, v -> c.renewable.belowY = v, 11, -64, 320)
                    .toggle(t("deepslate_from_flow"), () -> c.renewable.deepslateFromFlow, v -> c.renewable.deepslateFromFlow = v, true)
                    .toggle(t("cobbled_deepslate"), () -> c.renewable.cobbledDeepslate, v -> c.renewable.cobbledDeepslate = v, true)
                    .toggle(t("calcite"), () -> c.renewable.calcite, v -> c.renewable.calcite = v, true);
        }

        Config pushed = edit;
        b.onSave(() -> {
            if (info.hammerEnabled()) ClientBridge.setHammer(active[0] == info.active() ? -1 : active[0] ? 1 : 0, radius[0] == info.radius() ? -1 : radius[0]);
            if (pushed != null && !pushed.toJson().equals(info.configJson())) ClientBridge.pushConfig(pushed.toJson());
        });
        return b.build(parent);
    }

    private static String size(int r) {
        int d = 2 * r + 1;
        return d + "x" + d + "x" + d;
    }
}
