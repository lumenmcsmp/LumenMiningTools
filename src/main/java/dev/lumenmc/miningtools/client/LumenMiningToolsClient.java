package dev.lumenmc.miningtools.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.lumenmc.miningtools.LumenMiningTools;
import dev.lumenmc.miningtools.net.HammerSet;
import dev.lumenmc.miningtools.net.StateInfo;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Optional client part: hammer keys and the settings screen. The server decides everything. */
public class LumenMiningToolsClient implements ClientModInitializer {
    private static KeyMapping toggleKey;
    private static KeyMapping sizeKey;
    private static KeyMapping settingsKey;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(LumenMiningTools.MOD_ID, "main"));
        toggleKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.lumenminingtools.toggle", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), category));
        sizeKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.lumenminingtools.size", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), category));
        settingsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.lumenminingtools.settings", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), category));

        ClientPlayNetworking.registerGlobalReceiver(StateInfo.TYPE, (payload, context) -> context.client().execute(() -> ClientState.set(payload)));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientState.reset());

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleKey.consumeClick()) send(client, new HammerSet(2, -1));
            while (sizeKey.consumeClick()) send(client, new HammerSet(-1, -2));
            while (settingsKey.consumeClick()) openSettings(client, client.gui.screen());
        });
    }

    private static void send(Minecraft client, HammerSet packet) {
        if (client.player == null) return;
        if (!ClientPlayNetworking.canSend(HammerSet.TYPE)) {
            client.player.sendOverlayMessage(Component.translatable("lumenminingtools.no_server"));
            return;
        }
        ClientPlayNetworking.send(packet);
    }

    /** The screen needs LumenUI; without it say so instead of crashing. */
    static void openSettings(Minecraft client, net.minecraft.client.gui.screens.Screen from) {
        if (!FabricLoader.getInstance().isModLoaded("lumenui")) {
            if (client.player != null) client.player.sendOverlayMessage(Component.translatable("lumenminingtools.need_lumenui"));
            return;
        }
        LibGate.open(client, from);
    }
}
