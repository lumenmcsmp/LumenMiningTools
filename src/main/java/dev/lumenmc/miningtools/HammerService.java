package dev.lumenmc.miningtools;

import dev.lumenmc.miningtools.logic.HammerShape;
import dev.lumenmc.miningtools.logic.IdList;
import dev.lumenmc.miningtools.logic.PlayerSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** The hammer: after a player breaks a block, breaks the blocks around it through the normal break path. */
public final class HammerService {
    /** The hammer's own breaks fire the break events too; this stops them from hammering again. */
    private static boolean running;

    private final Config.HammerConfig cfg;
    private final ToolGate gate;
    private final IdList unbreakable;
    private final TagLookup<Block> blockTags;
    private final Map<UUID, Long> lastCycle = new HashMap<>();

    public HammerService(Config.HammerConfig cfg) {
        this.cfg = cfg;
        this.gate = new ToolGate(cfg.tools, cfg.minEfficiency, cfg.hasteMode, cfg.minHasteLevel, cfg.blockOnMiningFatigue);
        this.unbreakable = new IdList(cfg.unbreakable);
        this.blockTags = new TagLookup<>(unbreakable, Registries.BLOCK);
    }

    public Config.HammerConfig config() {
        return cfg;
    }

    private PlayerSettings.Entry entry(ServerPlayer p) {
        return LumenMiningTools.store().entry(p, cfg);
    }

    /** True when this player can hammer right now with the item in their main hand. */
    public boolean canHammer(ServerPlayer p) {
        return cfg.enabled && entry(p).active && entry(p).radius > 0 && gate.ok(p, p.getMainHandItem());
    }

    // ---- player controls ----

    public void setActive(ServerPlayer p, boolean on) {
        entry(p).active = on;
        LumenMiningTools.store().save();
        say(p, "Turned " + (on ? "on" : "off") + " hammer");
        dev.lumenmc.miningtools.net.Sync.push(p);
    }

    public void toggle(ServerPlayer p) {
        setActive(p, !entry(p).active);
    }

    /** @return false if the radius is above the configured maximum */
    public boolean setRadius(ServerPlayer p, int radius) {
        if (radius < 0 || radius > cfg.maxRadius) return false;
        entry(p).radius = radius;
        LumenMiningTools.store().save();
        int d = HammerShape.size(radius);
        say(p, "Hammer mode " + d + "x" + d + "x" + d);
        dev.lumenmc.miningtools.net.Sync.push(p);
        return true;
    }

    /** Keybind: next size. */
    public void cycleRadius(ServerPlayer p) {
        setRadius(p, HammerShape.nextRadius(entry(p).radius, cfg.maxRadius));
    }

    /** Right-click with the tool: next size. */
    public void onUse(ServerPlayer p, BlockPos pos, Direction face) {
        if (!cfg.enabled || !cfg.cycleOnRightClick) return;
        if (cfg.cycleRequiresSneak && !p.isShiftKeyDown()) return;
        PlayerSettings.Entry e = entry(p);
        if (!e.active || !gate.ok(p, p.getMainHandItem())) return;
        long now = p.level().getGameTime();
        Long last = lastCycle.get(p.getUUID());
        if (last != null && now - last < 5) return; // one use event can arrive twice
        lastCycle.put(p.getUUID(), now);
        setRadius(p, HammerShape.nextRadius(e.radius, cfg.maxRadius));
        preview(p, pos, face);
    }

    // ---- shape and filters ----

    private List<BlockPos> shape(ServerPlayer p, BlockPos center, Direction face, int radius) {
        Direction f = face != null ? face : Direction.orderedByNearest(p)[0].getOpposite();
        List<BlockPos> out = new ArrayList<>();
        for (int[] o : HammerShape.offsets(radius, cfg.shape, f.getAxis().ordinal())) out.add(center.offset(o[0], o[1], o[2]));
        return out;
    }

    private boolean candidate(ServerLevel level, ServerPlayer p, BlockPos np, float centerHardness, ItemStack tool) {
        if (!level.hasChunkAt(np)) return false; // never load chunks just to hammer them
        BlockState ns = level.getBlockState(np);
        if (ns.isAir() || ns.getBlock() instanceof LiquidBlock) return false;
        // spawn protection and the world border are only checked by vanilla for the block the player clicked
        if (!level.mayInteract(p, np)) return false;
        if (unbreakable.matches(BuiltInRegistries.BLOCK.getKey(ns.getBlock()).toString(), blockTags.in(ns::is))) return false;
        float h = ns.getDestroySpeed(level, np);
        if (h < 0) return false;
        if (cfg.hardnessCap && h > centerHardness) return false;
        if (cfg.skipBlockEntities && level.getBlockEntity(np) != null) return false;
        return !cfg.onlyEffectiveBlocks || (tool.getDestroySpeed(ns) > 1.0F && tool.isCorrectToolForDrops(ns));
    }

    // ---- preview ----

    /** Portal particles on the blocks the next swing would break. */
    public void preview(ServerPlayer p, BlockPos center, Direction face) {
        if (!cfg.preview || !canHammer(p) || !(p.level() instanceof ServerLevel level)) return;
        BlockState cs = level.getBlockState(center);
        float ch = cs.getDestroySpeed(level, center);
        ItemStack tool = p.getMainHandItem();
        for (BlockPos np : shape(p, center, face, entry(p).radius)) {
            if (!candidate(level, p, np, ch, tool)) continue;
            level.sendParticles(p, ParticleTypes.PORTAL, false, false, np.getX() + 0.5, np.getY() + 0.5, np.getZ() + 0.5, 3, 0.1, 0.1, 0.1, 0.1);
        }
    }

    // ---- breaking ----

    /** Called after a player broke {@code pos}. */
    public void afterBreak(ServerLevel level, ServerPlayer p, BlockPos pos, BlockState state) {
        if (running || !canHammer(p)) return;
        ItemStack tool = p.getMainHandItem();
        Direction face = p.gameMode instanceof FaceTracker t ? t.lumenminingtools$faceAt(pos) : null;
        float ch = state.getDestroySpeed(level, pos);
        int radius = entry(p).radius;

        Set<Integer> knownDrops = new HashSet<>();
        AABB box = new AABB(pos).inflate(radius + 1);
        if (cfg.dropsToPlayer) for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, box)) knownDrops.add(e.getId());
        int damageAfterCenter = tool.getDamageValue();

        running = true;
        try {
            for (BlockPos np : shape(p, pos, face, radius)) {
                if (tool.isEmpty()) break; // the tool broke
                if (!candidate(level, p, np, ch, tool)) continue;
                p.gameMode.destroyBlock(np); // fires the break events, so protection mods can say no
            }
        } finally {
            running = false;
        }
        if (cfg.durability == Config.Durability.PER_SWING && !tool.isEmpty()) tool.setDamageValue(damageAfterCenter);
        if (cfg.dropsToPlayer) {
            for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, box)) {
                if (knownDrops.contains(e.getId())) continue;
                e.setPos(p.getX(), p.getY(), p.getZ());
                e.setNoPickUpDelay();
            }
        }
    }

    private static void say(ServerPlayer p, String text) {
        p.sendSystemMessage(Component.literal(text), true);
    }
}
