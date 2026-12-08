package dev.lumenmc.miningtools.client;

import dev.lumenmc.miningtools.net.StateInfo;

/** What the server last told this client. Null when the server does not have LumenMiningTools. */
final class ClientState {
    private static StateInfo info;

    private ClientState() {
    }

    static StateInfo info() {
        return info;
    }

    static void set(StateInfo i) {
        info = i;
    }

    static void reset() {
        info = null;
    }
}
