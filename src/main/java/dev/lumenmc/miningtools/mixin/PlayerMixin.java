package dev.lumenmc.miningtools.mixin;

import dev.lumenmc.miningtools.LumenMiningTools;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerMixin {
    /**
     * Idea and conditions from nicguzzo/deepslateinstamine (Apache-2.0). Runs after vanilla has computed the speed
     * (tool, Efficiency, haste...), so the result is that speed times the configured factor.
     */
    @Inject(method = "getDestroySpeed(Lnet/minecraft/world/level/block/state/BlockState;)F", at = @At("RETURN"), cancellable = true)
    private void lumenminingtools$instamine(BlockState state, CallbackInfoReturnable<Float> cir) {
        float base = cir.getReturnValueF();
        float speed = LumenMiningTools.instamine().speed((Player) (Object) this, state, base);
        if (speed != base) cir.setReturnValue(speed);
    }
}
