package dev.lumenmc.miningtools.gametest;

import dev.lumenmc.miningtools.Config;
import dev.lumenmc.miningtools.LumenMiningTools;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Headless dedicated-server test (./gradlew runServerTest): a fake survival player presses "start destroy" on a block
 * through the real ServerPlayerGameMode, and the block must be gone in the same tick only when the rules say so.
 * Exits 0 on success, 1 on failure.
 */
public class ServerTest implements ModInitializer {
    private int ticks;
    private boolean failed;
    private int seq;
    private BlockPos denied;
    private ItemStack eff5;
    private ServerPlayer player;

    @Override
    public void onInitialize() {
        if (!Boolean.getBoolean("lumenminingtools.servertest")) return;
        ServerTickEvents.END_SERVER_TICK.register(this::tick);
    }

    private void tick(MinecraftServer server) {
        ticks++;
        if (ticks == 10) {
            // chunks must be force loaded a few ticks before use, or entities (dropped items) added to them are not visible yet
            ServerLevel l = server.overworld();
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) l.setChunkForced((2000 >> 4) + dx, (2000 >> 4) + dz, true);
            return;
        }
        if (ticks != 60) return;
        try {
            run(server);
        } catch (Throwable t) {
            t.printStackTrace();
            fail("exception " + t);
        }
        System.out.println("[lumenminingtools-test] " + (failed ? "FAILED" : "ALL CHECKS PASSED"));
        Runtime.getRuntime().halt(failed ? 1 : 0);
    }

    private void run(MinecraftServer server) {
        ServerLevel level = server.overworld();
        BlockPos base = new BlockPos(2000, 80, 2000);
        level.setChunkForced(base.getX() >> 4, base.getZ() >> 4, true);
        level.getChunk(base.getX() >> 4, base.getZ() >> 4);
        ServerPlayer p = FakePlayer.get(level);
        p.setPos(base.getX() + 0.5, base.getY(), base.getZ() + 0.5);

        var ench = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        eff5 = new ItemStack(Items.NETHERITE_PICKAXE);
        player = p;
        eff5.enchant(ench.getOrThrow(Enchantments.EFFICIENCY), 5);
        ItemStack eff4 = new ItemStack(Items.NETHERITE_PICKAXE);
        eff4.enchant(ench.getOrThrow(Enchantments.EFFICIENCY), 4);
        ItemStack diamond5 = new ItemStack(Items.DIAMOND_PICKAXE);
        diamond5.enchant(ench.getOrThrow(Enchantments.EFFICIENCY), 5);

        LumenMiningTools.apply(new Config());
        // sanity: without any rule match nothing instabreaks (stone is not in the list)
        check("stone, Eff V + Haste II: normal mining", !breaks(level, p, base, Blocks.STONE, eff5, haste(1, true)));

        check("deepslate, Eff V netherite + beacon Haste II", breaks(level, p, base, Blocks.DEEPSLATE, eff5, haste(1, true)));
        check("obsidian, Eff V netherite + beacon Haste II", breaks(level, p, base, Blocks.OBSIDIAN, eff5, haste(1, true)));
        check("glass, Eff V netherite + potion Haste II", breaks(level, p, base, Blocks.GLASS, eff5, haste(1, false)));
        check("deepslate, Efficiency IV", !breaks(level, p, base, Blocks.DEEPSLATE, eff4, haste(1, true)));
        check("deepslate, Haste I only", !breaks(level, p, base, Blocks.DEEPSLATE, eff5, haste(0, true)));
        check("deepslate, no haste", !breaks(level, p, base, Blocks.DEEPSLATE, eff5, null));
        check("deepslate, diamond pickaxe", !breaks(level, p, base, Blocks.DEEPSLATE, diamond5, haste(1, true)));
        check("bedrock is never broken", !breaks(level, p, base, Blocks.BEDROCK, eff5, haste(1, true)));

        p.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 600, 0));
        check("deepslate with Mining Fatigue", !breaks(level, p, base, Blocks.DEEPSLATE, eff5, haste(1, true)));
        p.removeEffect(MobEffects.MINING_FATIGUE);

        Config c = Config.parse("{\"instamine\":{\"hasteMode\":\"BEACON_ONLY\"}}");
        LumenMiningTools.apply(c);
        check("BEACON_ONLY: beacon haste works", breaks(level, p, base, Blocks.DEEPSLATE, eff5, haste(1, true)));
        check("BEACON_ONLY: potion haste does not", !breaks(level, p, base, Blocks.DEEPSLATE, eff5, haste(1, false)));

        LumenMiningTools.apply(Config.parse("{\"instamine\":{\"hasteMode\":\"NONE\",\"minEfficiency\":0}}"));
        check("NONE/0: plain netherite pickaxe, no haste", breaks(level, p, base, Blocks.DEEPSLATE, new ItemStack(Items.NETHERITE_PICKAXE), null));

        LumenMiningTools.apply(Config.parse("{\"instamine\":{\"enabled\":false}}"));
        check("disabled: nothing instabreaks", !breaks(level, p, base, Blocks.DEEPSLATE, eff5, haste(1, true)));

        LumenMiningTools.apply(Config.parse("{\"instamine\":{\"tools\":[\"#minecraft:pickaxes\"],\"blocks\":[\"#minecraft:logs\"]}}"));
        check("tags: oak log with a pickaxe from #pickaxes", breaks(level, p, base, Blocks.OAK_LOG, eff5, haste(1, true)));
        check("tags: deepslate is not in #logs", !breaks(level, p, base, Blocks.DEEPSLATE, eff5, haste(1, true)));

        hammerTests(server, level, p, base);
        renewableTests(level);
        Config edited = Config.parse("{}");
        edited.hammer.maxRadius = 3;
        edited.renewable.belowY = 20;
        LumenMiningTools.applyAndSave(edited);
        check("operator settings push: applied live and written to config/lumenminingtools.json",
                LumenMiningTools.config().hammer.maxRadius == 3 && LumenMiningTools.config().renewable.belowY == 20
                        && java.nio.file.Files.exists(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("lumenminingtools.json")));
        LumenMiningTools.applyAndSave(Config.parse("{}"));
        check("a fake player without permissions is not an operator", !dev.lumenmc.miningtools.net.Sync.isOp(player));
    }

    // ------------------------------------------------------------------ hammer

    private static final BlockPos CENTER = new BlockPos(2000, 80, 2000);

    private void cube(ServerLevel level, int r, Block block) {
        for (int dx = -r; dx <= r; dx++)
            for (int dy = -r; dy <= r; dy++)
                for (int dz = -r; dz <= r; dz++)
                    level.setBlock(CENTER.offset(dx, dy, dz), block.defaultBlockState(), 2);
    }

    private int remaining(ServerLevel level, int r) {
        int n = 0;
        for (int dx = -r; dx <= r; dx++)
            for (int dy = -r; dy <= r; dy++)
                for (int dz = -r; dz <= r; dz++)
                    if (!level.getBlockState(CENTER.offset(dx, dy, dz)).isAir()) n++;
        return n;
    }

    private void clear(ServerLevel level) {
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, new AABB(CENTER).inflate(30))) e.discard();
        cube(level, 3, Blocks.AIR);
    }

    /** Arms the player (tool + beacon Haste II), sets the hammer state and a config, then breaks the centre by hand. */
    private void swing(ServerLevel level, String json, boolean active, int radius, ItemStack tool, MobEffectInstance haste, Direction faceOrNull) {
        LumenMiningTools.apply(Config.parse(json));
        var h = LumenMiningTools.hammer();
        LumenMiningTools.store().entry(player, LumenMiningTools.config().hammer).active = active;
        LumenMiningTools.store().entry(player, LumenMiningTools.config().hammer).radius = radius;
        player.removeEffect(MobEffects.HASTE);
        if (haste != null) player.addEffect(haste);
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        if (faceOrNull != null) {
            player.gameMode.handleBlockBreakAction(CENTER, Action.START_DESTROY_BLOCK, faceOrNull, level.getMaxY(), ++seq);
        } else {
            player.gameMode.destroyBlock(CENTER);
        }
    }

    private void hammerTests(MinecraftServer server, ServerLevel level, ServerPlayer p, BlockPos unused) {
        // protection mods: this listener refuses one position
        PlayerBlockBreakEvents.BEFORE.register((lvl, pl, pos, st, be) -> !pos.equals(denied));
        String cube = "{\"hammer\":{}}";
        MobEffectInstance beacon = haste(1, true);

        clear(level); cube(level, 2, Blocks.STONE);
        swing(level, cube, true, 1, eff5.copy(), beacon, null);
        check("hammer 3x3x3: 27 stone gone, the rest of the 5x5x5 stays", remaining(level, 1) == 0 && remaining(level, 2) == 125 - 27);

        clear(level); cube(level, 2, Blocks.STONE);
        swing(level, cube, true, 2, eff5.copy(), beacon, null);
        check("hammer 5x5x5: all 125 gone", remaining(level, 2) == 0);

        clear(level); cube(level, 1, Blocks.STONE);
        swing(level, cube, false, 1, eff5.copy(), beacon, null);
        check("hammer off: only the mined block breaks", remaining(level, 1) == 26);

        clear(level); cube(level, 1, Blocks.STONE);
        swing(level, cube, true, 1, eff5.copy(), null, null);
        check("no haste: only the mined block breaks", remaining(level, 1) == 26);

        clear(level); cube(level, 1, Blocks.STONE);
        swing(level, cube, true, 0, eff5.copy(), beacon, null);
        check("radius 0 (1x1x1): only the mined block breaks", remaining(level, 1) == 26);

        clear(level); cube(level, 1, Blocks.STONE);
        level.setBlock(CENTER.offset(1, 0, 0), Blocks.OBSIDIAN.defaultBlockState(), 2);
        level.setBlock(CENTER.offset(0, 1, 0), Blocks.DEEPSLATE.defaultBlockState(), 2);
        level.setBlock(CENTER.offset(0, 0, 1), Blocks.BEDROCK.defaultBlockState(), 2);
        swing(level, cube, true, 1, eff5.copy(), beacon, null);
        check("hardness cap + unbreakable: obsidian, deepslate and bedrock stay, 24 stone go",
                remaining(level, 1) == 3 && !level.getBlockState(CENTER.offset(1, 0, 0)).isAir()
                        && !level.getBlockState(CENTER.offset(0, 1, 0)).isAir() && !level.getBlockState(CENTER.offset(0, 0, 1)).isAir());

        clear(level); cube(level, 1, Blocks.STONE);
        level.setBlock(CENTER.offset(1, 0, 0), Blocks.OBSIDIAN.defaultBlockState(), 2);
        swing(level, "{\"hammer\":{\"hardnessCap\":false}}", true, 1, eff5.copy(), beacon, null);
        check("hardnessCap off: obsidian goes too", remaining(level, 1) == 0);

        clear(level); cube(level, 1, Blocks.STONE);
        level.setBlock(CENTER.offset(1, 0, 0), Blocks.CHEST.defaultBlockState(), 2);
        swing(level, cube, true, 1, eff5.copy(), beacon, null);
        check("a chest next to the hammer is skipped", remaining(level, 1) == 1 && level.getBlockState(CENTER.offset(1, 0, 0)).is(Blocks.CHEST));

        clear(level); cube(level, 1, Blocks.STONE);
        denied = CENTER.offset(0, -1, 0);
        swing(level, cube, true, 1, eff5.copy(), beacon, null);
        denied = null;
        check("a protection listener can veto one extra block", remaining(level, 1) == 1 && !level.getBlockState(CENTER.offset(0, -1, 0)).isAir());

        clear(level); cube(level, 1, Blocks.STONE);
        swing(level, "{\"instamine\":{\"blocks\":[\"minecraft:stone\"]},\"hammer\":{\"shape\":\"FACE_PLANE\"}}", true, 1, eff5.copy(), beacon, Direction.UP);
        check("FACE_PLANE mining the top face: the y layer (9) goes, 18 stay",
                level.getBlockState(CENTER).isAir() && remaining(level, 1) == 18 && level.getBlockState(CENTER.offset(1, 0, 1)).isAir()
                        && !level.getBlockState(CENTER.offset(0, 1, 0)).isAir() && !level.getBlockState(CENTER.offset(0, -1, 0)).isAir());

        clear(level); cube(level, 1, Blocks.STONE);
        swing(level, "{\"instamine\":{\"blocks\":[\"minecraft:stone\"]},\"hammer\":{\"shape\":\"FACE_PLANE\"}}", true, 1, eff5.copy(), beacon, Direction.EAST);
        check("FACE_PLANE mining an east face: the x layer (9) goes",
                remaining(level, 1) == 18 && level.getBlockState(CENTER.offset(0, 1, 1)).isAir() && !level.getBlockState(CENTER.offset(1, 0, 0)).isAir());

        clear(level); cube(level, 1, Blocks.STONE);
        ItemStack perBlock = new ItemStack(Items.NETHERITE_PICKAXE);
        perBlock.set(net.minecraft.core.component.DataComponents.ENCHANTMENTS, eff5.get(net.minecraft.core.component.DataComponents.ENCHANTMENTS));
        swing(level, cube, true, 1, perBlock, beacon, null);
        int dmgBlock = player.getMainHandItem().getDamageValue();
        clear(level); cube(level, 1, Blocks.STONE);
        ItemStack perSwing = perBlock.copy();
        perSwing.setDamageValue(0);
        swing(level, "{\"hammer\":{\"durability\":\"PER_SWING\"}}", true, 1, perSwing, beacon, null);
        int dmgSwing = player.getMainHandItem().getDamageValue();
        check("durability PER_BLOCK costs 27, PER_SWING costs 1 (got " + dmgBlock + " and " + dmgSwing + ")", dmgBlock == 27 && dmgSwing == 1);

        // drops: stand 10 blocks away so we can tell where the items end up
        clear(level); cube(level, 1, Blocks.STONE);
        player.setPos(CENTER.getX() + 10.5, CENTER.getY(), CENTER.getZ() + 0.5);
        swing(level, cube, true, 1, eff5.copy(), beacon, null);
        long near = level.getEntitiesOfClass(ItemEntity.class, new AABB(CENTER).inflate(3)).size();
        clear(level); cube(level, 1, Blocks.STONE);
        swing(level, "{\"hammer\":{\"dropsToPlayer\":true}}", true, 1, eff5.copy(), beacon, null);
        long atPlayer = level.getEntitiesOfClass(ItemEntity.class, new AABB(player.blockPosition()).inflate(2)).size();
        check("drops: stay at the blocks by default (" + near + "), go to the player with dropsToPlayer (" + atPlayer + ")", near > 0 && atPlayer > 0);
        player.setPos(CENTER.getX() + 0.5, CENTER.getY(), CENTER.getZ() + 0.5);

        // enchantments: the extra blocks must see Silk Touch / Fortune of the tool
        var ench = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        clear(level); cube(level, 1, Blocks.STONE);
        ItemStack silk = eff5.copy();
        silk.enchant(ench.getOrThrow(Enchantments.SILK_TOUCH), 1);
        swing(level, cube, true, 1, silk, beacon, null);
        long stoneDrops = 0, cobbleDrops = 0;
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, new AABB(CENTER).inflate(4))) {
            if (e.getItem().is(Items.STONE)) stoneDrops += e.getItem().getCount();
            if (e.getItem().is(Items.COBBLESTONE)) cobbleDrops += e.getItem().getCount();
        }
        check("Silk Touch on the extra blocks: stone (" + stoneDrops + "), no cobblestone (" + cobbleDrops + ")", stoneDrops >= 20 && cobbleDrops == 0);

        clear(level); cube(level, 1, Blocks.COAL_ORE);
        ItemStack fortune = eff5.copy();
        fortune.enchant(ench.getOrThrow(Enchantments.FORTUNE), 3);
        swing(level, cube, true, 1, fortune, beacon, null);
        long coal = 0;
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, new AABB(CENTER).inflate(4))) if (e.getItem().is(Items.COAL)) coal += e.getItem().getCount();
        check("Fortune III on 27 coal ore: more than 27 coal (" + coal + ")", coal > 27);

        clear(level); cube(level, 1, Blocks.COAL_ORE);
        swing(level, cube, true, 1, eff5.copy(), beacon, null);
        long coalPlain = 0;
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, new AABB(CENTER).inflate(4))) if (e.getItem().is(Items.COAL)) coalPlain += e.getItem().getCount();
        check("no Fortune: exactly 27 coal (" + coalPlain + ")", coalPlain == 27);

        // onlyEffectiveBlocks (default off): the hammer breaks dirt too, on makes a pickaxe leave it alone
        clear(level); cube(level, 1, Blocks.STONE);
        level.setBlock(CENTER.offset(1, 0, 0), Blocks.DIRT.defaultBlockState(), 2);
        level.setBlock(CENTER.offset(0, 1, 0), Blocks.OAK_LOG.defaultBlockState(), 2);
        swing(level, "{\"hammer\":{\"onlyEffectiveBlocks\":true}}", true, 1, eff5.copy(), beacon, null);
        check("onlyEffectiveBlocks on: dirt and a log next to stone stay with a pickaxe", remaining(level, 1) == 2);
        clear(level); cube(level, 1, Blocks.STONE);
        level.setBlock(CENTER.offset(1, 0, 0), Blocks.DIRT.defaultBlockState(), 2);
        swing(level, cube, true, 1, eff5.copy(), beacon, null);
        check("onlyEffectiveBlocks off (default): dirt goes too", remaining(level, 1) == 0);

        // vanilla only checks spawn protection / world border for the clicked block: the extras must respect them too
        clear(level); cube(level, 1, Blocks.STONE);
        var border = level.getWorldBorder();
        double oldSize = border.getSize(), oldX = border.getCenterX(), oldZ = border.getCenterZ();
        border.setCenter(CENTER.getX() + 0.5, CENTER.getZ() + 0.5);
        border.setSize(1.0); // only the column x=2000,z=2000 is inside
        swing(level, cube, true, 1, eff5.copy(), beacon, null);
        border.setSize(oldSize);
        border.setCenter(oldX, oldZ);
        check("world border: hammer only breaks the extra blocks inside the border (remaining " + remaining(level, 1) + ")",
                remaining(level, 1) == 27 - 3 && level.getBlockState(CENTER.offset(1, 0, 0)).is(Blocks.STONE));

        // a malformed tag id in the config must not crash or half-apply
        clear(level); cube(level, 1, Blocks.STONE);
        boolean threw = false;
        try {
            swing(level, "{\"instamine\":{\"tools\":[\"#Bad Tag\"],\"blocks\":[\"#Bad Tag\"]},\"hammer\":{\"tools\":[\"#Bad Tag\",\"minecraft:netherite_pickaxe\"],\"unbreakable\":[\"#Bad Tag\"]}}",
                    true, 1, eff5.copy(), beacon, null);
        } catch (RuntimeException e) {
            threw = true;
        }
        check("malformed #tag in the config is ignored (threw=" + threw + ", remaining " + remaining(level, 1) + ")", !threw && remaining(level, 1) == 0);

        // right-click cycle (and the double-event guard)
        clear(level);
        LumenMiningTools.apply(Config.parse(cube));
        LumenMiningTools.store().entry(player, LumenMiningTools.config().hammer).active = true;
        LumenMiningTools.store().entry(player, LumenMiningTools.config().hammer).radius = 1;
        player.removeEffect(MobEffects.HASTE);
        player.addEffect(beacon);
        player.setItemInHand(InteractionHand.MAIN_HAND, eff5.copy());
        var hit = new BlockHitResult(Vec3.atCenterOf(CENTER), Direction.UP, CENTER, false);
        UseBlockCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND, hit);
        int r1 = LumenMiningTools.store().entry(player, LumenMiningTools.config().hammer).radius;
        UseBlockCallback.EVENT.invoker().interact(player, level, InteractionHand.MAIN_HAND, hit);
        int r2 = LumenMiningTools.store().entry(player, LumenMiningTools.config().hammer).radius;
        check("right-click cycles 1 -> 2, and a second event in the same tick is ignored (" + r1 + ", " + r2 + ")", r1 == 2 && r2 == 2);

        // commands
        var src = player.createCommandSourceStack();
        server.getCommands().performPrefixedCommand(src, "lumenhammer off");
        boolean off = !LumenMiningTools.store().entry(player, LumenMiningTools.config().hammer).active;
        server.getCommands().performPrefixedCommand(src, "lumenhammer");
        boolean on = LumenMiningTools.store().entry(player, LumenMiningTools.config().hammer).active;
        server.getCommands().performPrefixedCommand(src, "lumenhammer size 3");
        int r3 = LumenMiningTools.store().entry(player, LumenMiningTools.config().hammer).radius;
        server.getCommands().performPrefixedCommand(src, "lumenhammer size 4");
        server.getCommands().performPrefixedCommand(src, "lumenhammer size 9");
        int r4 = LumenMiningTools.store().entry(player, LumenMiningTools.config().hammer).radius;
        check("/hammer off, /hammer toggles on, size 3 -> radius 1, even and too-big sizes are refused", off && on && r3 == 1 && r4 == 1);

        // radius cap: an old file with 4 is cut to 3 on load, and neither the command nor the client packet goes past it
        var cfgFile = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("lumenminingtools.json");
        try {
            java.nio.file.Files.writeString(cfgFile, "{\"hammer\":{\"maxRadius\":4,\"defaultRadius\":4}}");
            LumenMiningTools.apply(Config.load(cfgFile, LumenMiningTools.config()));
            String saved = java.nio.file.Files.readString(cfgFile);
            check("old config with radius 4 is cut to 3, also in the file", LumenMiningTools.config().hammer.maxRadius == 3
                    && Config.parse(saved).hammer.defaultRadius == 3 && saved.contains("\"maxRadius\": 3"));
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        LumenMiningTools.store().entry(player, LumenMiningTools.config().hammer).radius = 4;
        check("a saved player radius of 4 is cut to 3", LumenMiningTools.store().entry(player, LumenMiningTools.config().hammer).radius == 3);
        server.getCommands().performPrefixedCommand(src, "lumenhammer size 1");
        server.getCommands().performPrefixedCommand(src, "lumenhammer size 9");
        int afterNine = LumenMiningTools.store().entry(player, LumenMiningTools.config().hammer).radius;
        server.getCommands().performPrefixedCommand(src, "lumenhammer size 7");
        check("/hammer size 9 refused, 7 accepted", afterNine == 0 && LumenMiningTools.store().entry(player, LumenMiningTools.config().hammer).radius == 3);
        check("a client asking for radius 4 is refused", !LumenMiningTools.hammer().setRadius(player, 4)
                && LumenMiningTools.store().entry(player, LumenMiningTools.config().hammer).radius == 3);

        check("settings are written to the world folder", java.nio.file.Files.exists(server.getWorldPath(LevelResource.ROOT).resolve("lumenminingtools_players.json")));
        clear(level);
    }

    // ------------------------------------------------------------------ renewable deepslate

    private void renewableTests(ServerLevel level) {
        LumenMiningTools.apply(Config.parse("{}"));
        BlockPos low = new BlockPos(2010, 5, 2010), high = new BlockPos(2010, 40, 2020);
        for (BlockPos b : new BlockPos[] {low, high}) {
            for (int dx = -2; dx <= 2; dx++) for (int dy = -2; dy <= 2; dy++) for (int dz = -2; dz <= 2; dz++)
                level.setBlock(b.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2);
        }
        // lava flowing down onto water
        for (BlockPos b : new BlockPos[] {low, high}) {
            level.setBlock(b.below(), Blocks.WATER.defaultBlockState(), 2);
            level.setBlock(b, Blocks.LAVA.defaultBlockState(), 2);
            Fluids.LAVA.tick(level, b, level.getBlockState(b), level.getFluidState(b));
        }
        check("lava flowing onto water below Y 11 makes deepslate", level.getBlockState(low.below()).is(Blocks.DEEPSLATE));
        check("lava flowing onto water above Y 11 stays vanilla (stone)", level.getBlockState(high.below()).is(Blocks.STONE));

        // flowing lava next to water
        BlockState flowing = Blocks.LAVA.defaultBlockState().setValue(LiquidBlock.LEVEL, 3);
        for (BlockPos b : new BlockPos[] {low, high}) {
            level.setBlock(b.north().east(), Blocks.WATER.defaultBlockState(), 2);
            level.setBlock(b.north(), flowing, 3);
        }
        check("flowing lava + water below Y 11 makes cobbled deepslate", level.getBlockState(low.north()).is(Blocks.COBBLED_DEEPSLATE));
        check("flowing lava + water above Y 11 makes cobblestone", level.getBlockState(high.north()).is(Blocks.COBBLESTONE) || level.getBlockState(high.north()).is(Blocks.STONE));

        // calcite: soul soil under, blue ice beside
        BlockPos c = low.offset(0, 0, -2).above(1);
        level.setBlock(c.below(), Blocks.SOUL_SOIL.defaultBlockState(), 2);
        level.setBlock(c.west(), Blocks.BLUE_ICE.defaultBlockState(), 2);
        level.setBlock(c, flowing, 3);
        check("flowing lava on soul soil beside blue ice makes calcite", level.getBlockState(c).is(Blocks.CALCITE));

        // switched off
        LumenMiningTools.apply(Config.parse("{\"renewable\":{\"enabled\":false}}"));
        level.setBlock(low.below(), Blocks.WATER.defaultBlockState(), 2);
        level.setBlock(low, Blocks.LAVA.defaultBlockState(), 2);
        Fluids.LAVA.tick(level, low, level.getBlockState(low), level.getFluidState(low));
        check("renewable disabled: vanilla behaviour (stone)", level.getBlockState(low.below()).is(Blocks.STONE));
        LumenMiningTools.apply(Config.parse("{}"));
    }

    private static MobEffectInstance haste(int amplifier, boolean ambient) {
        return new MobEffectInstance(MobEffects.HASTE, 600, amplifier, ambient, true);
    }

    /** Places the block, gives the player the tool and effect, presses start-destroy; true when the block is gone. */
    private boolean breaks(ServerLevel level, ServerPlayer p, BlockPos pos, Block block, ItemStack tool, MobEffectInstance effect) {
        p.removeEffect(MobEffects.HASTE);
        if (effect != null) p.addEffect(effect);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, tool.copy());
        level.setBlock(pos, block.defaultBlockState(), 2);
        p.gameMode.handleBlockBreakAction(pos, Action.START_DESTROY_BLOCK, Direction.UP, level.getMaxY(), ++seq);
        boolean gone = level.getBlockState(pos).isAir();
        // clean up whatever is left and any pending destroy state
        p.gameMode.handleBlockBreakAction(pos, Action.ABORT_DESTROY_BLOCK, Direction.UP, level.getMaxY(), ++seq);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        return gone;
    }

    private void check(String what, boolean ok) {
        System.out.println("[lumenminingtools-test] " + (ok ? "ok   " : "FAIL ") + what);
        if (!ok) failed = true;
    }

    private void fail(String msg) {
        System.out.println("[lumenminingtools-test] FAIL " + msg);
        failed = true;
    }
}
