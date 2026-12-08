package dev.leivur.miningtools.client;

import dev.leivur.miningtools.net.ConfigPush;
import dev.leivur.miningtools.net.HammerSet;
import dev.leivur.miningtools.net.StateInfo;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Small public door for the LeivurUI screen (kept free of LeivurUI types). */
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
