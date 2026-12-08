package dev.leivur.miningtools.mixin;

import dev.leivur.miningtools.FaceTracker;
import dev.leivur.miningtools.MiningTools;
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
    @Unique private BlockPos miningtools$pos;
    @Unique private Direction miningtools$face;

    @Inject(method = "handleBlockBreakAction", at = @At("HEAD"))
    private void miningtools$remember(BlockPos pos, ServerboundPlayerActionPacket.Action action, Direction face,
                                      int maxBuildHeight, int sequence, CallbackInfo ci) {
        if (action != ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK) return;
        miningtools$pos = pos.immutable();
        miningtools$face = face;
        MiningTools.hammer().preview(player, pos, face);
    }

    @Override
    public Direction miningtools$faceAt(BlockPos pos) {
        return pos.equals(miningtools$pos) ? miningtools$face : null;
    }
}
