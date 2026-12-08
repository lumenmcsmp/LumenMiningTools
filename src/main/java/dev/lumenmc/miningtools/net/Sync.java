package dev.lumenmc.miningtools.net;

import dev.lumenmc.miningtools.Config;
import dev.lumenmc.miningtools.LumenMiningTools;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

/** Optional client mod support. Without the mod on the client none of this is ever used. */
public final class Sync {
    private Sync() {
    }

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(HammerSet.TYPE, HammerSet.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ConfigPush.TYPE, ConfigPush.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(StateInfo.TYPE, StateInfo.CODEC);

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> push(handler.getPlayer()));

        ServerPlayNetworking.registerGlobalReceiver(HammerSet.TYPE, (payload, context) -> context.server().execute(() -> {
            ServerPlayer p = context.player();
            var hammer = LumenMiningTools.hammer();
            if (hammer.config().enabled) {
                if (payload.radius() == -2) hammer.cycleRadius(p);
                else if (payload.radius() >= 0) hammer.setRadius(p, payload.radius());
                if (payload.active() == 2) hammer.toggle(p);
                else if (payload.active() == 0 || payload.active() == 1) hammer.setActive(p, payload.active() == 1);
            }
            push(p);
        }));

        ServerPlayNetworking.registerGlobalReceiver(ConfigPush.TYPE, (payload, context) -> context.server().execute(() -> {
            ServerPlayer p = context.player();
            if (!isOp(p)) {
                LumenMiningTools.LOGGER.warn("{} tried to change the LumenMiningTools settings without permission", p.getGameProfile().name());
                return;
            }
            try {
                LumenMiningTools.applyAndSave(Config.parse(payload.json()));
            } catch (RuntimeException e) {
                LumenMiningTools.LOGGER.warn("Rejected a settings push from {}: {}", p.getGameProfile().name(), e.toString());
                return;
            }
            LumenMiningTools.LOGGER.info("{} changed the LumenMiningTools settings", p.getGameProfile().name());
            for (ServerPlayer other : context.server().getPlayerList().getPlayers()) push(other);
        }));
    }

    public static boolean isOp(ServerPlayer p) {
        return Commands.hasPermission(Commands.LEVEL_GAMEMASTERS).test(p.createCommandSourceStack());
    }

    /** Tells a client that has the mod its hammer state (and, for operators, the settings). */
    public static void push(ServerPlayer p) {
        if (p.connection == null || !ServerPlayNetworking.canSend(p, StateInfo.TYPE)) return;
        Config c = LumenMiningTools.config();
        var e = LumenMiningTools.store().entry(p, c.hammer);
        boolean op = isOp(p);
        ServerPlayNetworking.send(p, new StateInfo(c.hammer.enabled, e.active, e.radius, c.hammer.maxRadius, op, op ? c.toJson() : ""));
    }
}
