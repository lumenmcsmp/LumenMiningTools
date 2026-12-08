package dev.lumenmc.miningtools.mixin;

import com.google.common.collect.ImmutableList;
import dev.lumenmc.miningtools.Config;
import dev.lumenmc.miningtools.LumenMiningTools;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lava next to water makes cobbled deepslate or obsidian below the configured level; soul soil + blue ice makes calcite. */
@Mixin(LiquidBlock.class)
public abstract class LiquidBlockMixin {
    @Shadow @Final protected FlowingFluid fluid;
    @Shadow @Final public static ImmutableList<Direction> POSSIBLE_FLOW_DIRECTIONS;

    @Shadow
    protected abstract void fizz(LevelAccessor level, BlockPos pos);

    @Inject(method = "shouldSpreadLiquid", at = @At("HEAD"), cancellable = true)
    private void lumenminingtools$renewable(Level level, BlockPos pos, BlockState state, CallbackInfoReturnable<Boolean> cir) {
        Config.RenewableConfig r = LumenMiningTools.config().renewable;
        if (!r.enabled || pos.getY() >= r.belowY || !this.fluid.is(FluidTags.LAVA)) return;
        boolean soulSoil = level.getBlockState(pos.below()).is(Blocks.SOUL_SOIL);
        for (Direction direction : POSSIBLE_FLOW_DIRECTIONS) {
            BlockPos other = pos.relative(direction.getOpposite());
            if (r.cobbledDeepslate && level.getFluidState(other).is(FluidTags.WATER)) {
                Block block = level.getFluidState(pos).isSource() ? Blocks.OBSIDIAN : Blocks.COBBLED_DEEPSLATE;
                level.setBlockAndUpdate(pos, block.defaultBlockState());
                this.fizz(level, pos);
                cir.setReturnValue(false);
                return;
            }
            if (r.calcite && soulSoil && level.getBlockState(other).is(Blocks.BLUE_ICE)) {
                level.setBlockAndUpdate(pos, Blocks.CALCITE.defaultBlockState());
                this.fizz(level, pos);
                cir.setReturnValue(false);
                return;
            }
        }
    }
}
