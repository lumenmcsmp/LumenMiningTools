package dev.lumenmc.miningtools.client;

import dev.lumenmc.miningtools.net.ConfigPush;
import dev.lumenmc.miningtools.net.HammerSet;
import dev.lumenmc.miningtools.net.StateInfo;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Small public door for the LumenUI screen (kept free of LumenUI types). */
public final class ClientBridge {
    private ClientBridge() {
    }

    public static StateInfo info() {
        return ClientState.info();
    }

    public static void setHammer(int active, int radius) {
        if (ClientPlayNetworking.canSend(HammerSet.TYPE)) ClientPlayNetworking.send(new HammerSet(active, radius));
    }

    public static void pushConfig(String json) {
        if (ClientPlayNetworking.canSend(ConfigPush.TYPE)) ClientPlayNetworking.send(new ConfigPush(json));
    }
}
