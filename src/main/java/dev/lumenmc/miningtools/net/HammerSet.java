package dev.lumenmc.miningtools.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** C2S: change my hammer. {@code active}: 0 off, 1 on, 2 toggle, -1 keep. {@code radius}: -1 keep, -2 next size, else that radius. */
public record HammerSet(int active, int radius) implements CustomPacketPayload {
    public static final Type<HammerSet> TYPE = new Type<>(Identifier.fromNamespaceAndPath("lumenminingtools", "hammer_set_v2"));
    public static final StreamCodec<RegistryFriendlyByteBuf, HammerSet> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, HammerSet::active,
            ByteBufCodecs.VAR_INT, HammerSet::radius,
            HammerSet::new);

    @Override
    public Type<HammerSet> type() {
        return TYPE;
    }
}
