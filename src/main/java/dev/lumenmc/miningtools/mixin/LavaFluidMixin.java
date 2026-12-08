package dev.lumenmc.miningtools.mixin;

import dev.lumenmc.miningtools.Config;
import dev.lumenmc.miningtools.LumenMiningTools;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.LavaFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lava flowing down onto water makes deepslate below the configured level. Ported from deepslateinstamine (Apache-2.0). */
@Mixin(LavaFluid.class)
public abstract class LavaFluidMixin {
    @Inject(method = "spreadTo", at = @At("HEAD"), cancellable = true)
    private void lumenminingtools$deepslate(LevelAccessor level, BlockPos pos, BlockState state, Direction direction, FluidState fluid, CallbackInfo ci) {
        Config.RenewableConfig r = LumenMiningTools.config().renewable;
        if (!r.enabled || !r.deepslateFromFlow || pos.getY() >= r.belowY || direction != Direction.DOWN) return;
        if (!level.getFluidState(pos).is(FluidTags.WATER)) return;
        if (state.getBlock() instanceof LiquidBlock) level.setBlock(pos, Blocks.DEEPSLATE.defaultBlockState(), 3);
        level.levelEvent(1501, pos, 0); // the lava-meets-water fizz
        ci.cancel();
    }
}
