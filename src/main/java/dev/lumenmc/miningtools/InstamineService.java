package dev.lumenmc.miningtools;

import dev.lumenmc.miningtools.logic.IdList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;


/** Instamine: the speed multiplier for the right tool on the right block. Built once per config load. */
public final class InstamineService {
    private final Config.InstamineConfig cfg;
    private final ToolGate gate;
    private final IdList blocks;
    private final TagLookup<Block> blockTags;

    public InstamineService(Config.InstamineConfig cfg) {
        this.cfg = cfg;
        this.gate = new ToolGate(cfg.tools, cfg.minEfficiency, cfg.hasteMode, cfg.minHasteLevel, cfg.blockOnMiningFatigue);
        this.blocks = new IdList(cfg.blocks);
        this.blockTags = new TagLookup<>(blocks, Registries.BLOCK);
    }

    /**
     * The mining speed to use, or {@code base} when instamine does not apply. Only server players get it: the
     * server decides when a block breaks, so a vanilla client needs nothing.
     */
    public float speed(Player player, BlockState state, float base) {
        if (!cfg.enabled || !(player instanceof ServerPlayer)) return base;
        var stack = player.getMainHandItem();
        if (!gate.toolMatches(stack)) return base;
        boolean blockOk = blocks.matches(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString(),
                blockTags.in(state::is));
        if (!blockOk || !gate.ok(player, stack)) return base;
        return base * cfg.speedFactor;
    }
}
