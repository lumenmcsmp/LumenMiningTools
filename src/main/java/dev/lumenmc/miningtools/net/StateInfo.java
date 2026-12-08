package dev.lumenmc.miningtools.net;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** S2C: my hammer state and the limits. {@code configJson} is only filled for operators (empty otherwise). */
public record StateInfo(boolean hammerEnabled, boolean active, int radius, int maxRadius, boolean op, String configJson)
        implements CustomPacketPayload {
    public static final Type<StateInfo> TYPE = new Type<>(Identifier.fromNamespaceAndPath("lumenminingtools", "state_v2"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StateInfo> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, StateInfo::hammerEnabled,
            ByteBufCodecs.BOOL, StateInfo::active,
            ByteBufCodecs.VAR_INT, StateInfo::radius,
            ByteBufCodecs.VAR_INT, StateInfo::maxRadius,
            ByteBufCodecs.BOOL, StateInfo::op,
            ByteBufCodecs.stringUtf8(262144), StateInfo::configJson,
            StateInfo::new);

    @Override
    public Type<StateInfo> type() {
        return TYPE;
    }
}
