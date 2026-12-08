package dev.lumenmc.miningtools.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** C2S: operators replace the server settings. The server checks the permission, never the client. */
public record ConfigPush(String json) implements CustomPacketPayload {
    public static final Type<ConfigPush> TYPE = new Type<>(Identifier.fromNamespaceAndPath("lumenminingtools", "config_push_v2"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ConfigPush> CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(32000), ConfigPush::json,
            ConfigPush::new);

    @Override
    public Type<ConfigPush> type() {
        return TYPE;
    }
}
