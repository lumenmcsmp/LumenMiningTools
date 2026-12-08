package dev.lumenmc.miningtools;

import com.mojang.brigadier.Command;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.storage.LevelResource;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

/** Server-side mining tools. Nothing here needs the mod on the client. */
public final class LumenMiningTools implements ModInitializer {
    public static final String MOD_ID = "lumenminingtools";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static Path file;
    private static volatile Config config = new Config();
    private static volatile InstamineService instamine = new InstamineService(config.instamine);
    private static volatile HammerService hammer = new HammerService(config.hammer);
    private static final PlayerStore store = new PlayerStore();

    public static Config config() {
        return config;
    }

    public static InstamineService instamine() {
        return instamine;
    }

    public static HammerService hammer() {
        return hammer;
    }

    public static PlayerStore store() {
        return store;
    }

    /** Replaces the live settings (used by reload and by the headless test). */
    public static void apply(Config c) {
        InstamineService i = new InstamineService(c.instamine);
        HammerService h = new HammerService(c.hammer);
        config = c; // only after both services built, so a failure never leaves a half-applied config
        instamine = i;
        hammer = h;
    }

    /** Applies new settings and writes them to the file (used when an operator edits them in game). */
    public static void applyAndSave(Config c) {
        c.clamp();
        apply(c);
        try {
            java.nio.file.Files.writeString(file, c.toJson());
        } catch (java.io.IOException e) {
            LOGGER.error("Could not save {}", file, e);
        }
    }

    @Override
    public void onInitialize() {
        dev.lumenmc.miningtools.net.Sync.register();
        file = FabricLoader.getInstance().getConfigDir().resolve("lumenminingtools.json");
        LegacyMigration.tryCopy(FabricLoader.getInstance().getConfigDir().resolve("miningtools.json"), file);
        apply(Config.load(file, config));
        LOGGER.info("LumenMiningTools: instamine {} (speed x{}, Efficiency {}+, haste {})", config.instamine.enabled ? "on" : "off",
                config.instamine.speedFactor, config.instamine.minEfficiency, config.instamine.hasteMode);

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            Path root = server.getWorldPath(LevelResource.ROOT);
            Path players = root.resolve("lumenminingtools_players.json");
            LegacyMigration.tryCopy(root.resolve("miningtools_players.json"), players);
            store.load(players);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> store.save());

        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
            if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) hammer.afterBreak(sl, sp, pos, state);
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (hand == InteractionHand.MAIN_HAND && !level.isClientSide() && player instanceof ServerPlayer sp)
                hammer.onUse(sp, hit.getBlockPos(), hit.getDirection());
            return InteractionResult.PASS; // the normal right-click still happens
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> {
            dispatcher.register(Commands.literal("hammer")
                    .requires(Commands.hasPermission(Commands.LEVEL_ALL))
                    .executes(ctx -> {
                        ServerPlayer p = ctx.getSource().getPlayerOrException();
                        if (!hammer.config().enabled) {
                            ctx.getSource().sendFailure(Component.literal("The hammer is disabled on this server"));
                            return 0;
                        }
                        hammer.toggle(p);
                        return Command.SINGLE_SUCCESS;
                    })
                    .then(Commands.literal("on").executes(ctx -> {
                        hammer.setActive(ctx.getSource().getPlayerOrException(), true);
                        return Command.SINGLE_SUCCESS;
                    }))
                    .then(Commands.literal("off").executes(ctx -> {
                        hammer.setActive(ctx.getSource().getPlayerOrException(), false);
                        return Command.SINGLE_SUCCESS;
                    }))
                    .then(Commands.literal("size")
                            .then(Commands.argument("size", IntegerArgumentType.integer(1, dev.lumenmc.miningtools.logic.HammerShape.size(dev.lumenmc.miningtools.logic.HammerShape.MAX_RADIUS))).executes(ctx -> {
                                int size = IntegerArgumentType.getInteger(ctx, "size");
                                int max = 2 * hammer.config().maxRadius + 1;
                                if (size % 2 == 0 || size > max) {
                                    ctx.getSource().sendFailure(Component.literal("Size must be odd, from 1 to " + max + " (1, 3, 5...)"));
                                    return 0;
                                }
                                hammer.setRadius(ctx.getSource().getPlayerOrException(), (size - 1) / 2);
                                return Command.SINGLE_SUCCESS;
                            }))));
            for (String name : new String[]{"lumenminingtools", "miningtools"}) // "miningtools" = old name, kept as alias
                dispatcher.register(Commands.literal(name)
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("reload").executes(ctx -> {
                            apply(Config.load(file, config));
                            for (ServerPlayer other : ctx.getSource().getServer().getPlayerList().getPlayers())
                                dev.lumenmc.miningtools.net.Sync.push(other); // clients show the new limits
                            ctx.getSource().sendSuccess(() -> Component.literal("LumenMiningTools: settings reloaded"), true);
                            return Command.SINGLE_SUCCESS;
                        })));
        });
    }
}
