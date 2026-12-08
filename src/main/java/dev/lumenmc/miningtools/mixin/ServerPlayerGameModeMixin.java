package dev.lumenmc.miningtools.mixin;

import dev.lumenmc.miningtools.FaceTracker;
import dev.lumenmc.miningtools.LumenMiningTools;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin implements FaceTracker {
    @Shadow @Final protected ServerPlayer player;
    @Unique private BlockPos lumenminingtools$pos;
    @Unique private Direction lumenminingtools$face;

    @Inject(method = "handleBlockBreakAction", at = @At("HEAD"))
    private void lumenminingtools$remember(BlockPos pos, ServerboundPlayerActionPacket.Action action, Direction face,
                                      int maxBuildHeight, int sequence, CallbackInfo ci) {
        if (action != ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK) return;
        lumenminingtools$pos = pos.immutable();
        lumenminingtools$face = face;
        LumenMiningTools.hammer().preview(player, pos, face);
    }

    @Override
    public Direction lumenminingtools$faceAt(BlockPos pos) {
        return pos.equals(lumenminingtools$pos) ? lumenminingtools$face : null;
    }
}
