package com.supermartijn642.entangled.mixin;

import com.supermartijn642.entangled.RedstoneForwarding;
import net.minecraft.block.AbstractBlock;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.server.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractBlock.AbstractBlockState.class)
public class BlockStateBaseMixin {

    // There is no refmap, so both the development and the SRG method names are listed
    // @ModifyReturnValue can't be used: Forge 1.16 has no MixinExtras
    @Inject(
        method = {
            "getSignal(Lnet/minecraft/world/IBlockReader;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/util/Direction;)I",
            "func_185911_a(Lnet/minecraft/world/IBlockReader;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/util/Direction;)I"
        },
        at = @At("RETURN"),
        cancellable = true,
        remap = false
    )
    private void getSignal(IBlockReader level, BlockPos pos, Direction side, CallbackInfoReturnable<Integer> ci){
        int signal = ci.getReturnValue();
        if(signal < 15 && level instanceof ServerWorld){
            int forwardedSignal = RedstoneForwarding.getSignal((ServerWorld)level, pos, side);
            if(forwardedSignal > signal)
                ci.setReturnValue(forwardedSignal);
        }
    }

    // Many blocks use their regular signal as direct signal, which should not include the forwarded signal
    @Inject(
        method = {
            "getDirectSignal(Lnet/minecraft/world/IBlockReader;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/util/Direction;)I",
            "func_185893_b(Lnet/minecraft/world/IBlockReader;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/util/Direction;)I"
        },
        at = @At("HEAD"),
        remap = false
    )
    private void getDirectSignalHead(IBlockReader level, BlockPos pos, Direction side, CallbackInfoReturnable<Integer> ci){
        RedstoneForwarding.suppress(level);
    }

    @Inject(
        method = {
            "getDirectSignal(Lnet/minecraft/world/IBlockReader;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/util/Direction;)I",
            "func_185893_b(Lnet/minecraft/world/IBlockReader;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/util/Direction;)I"
        },
        at = @At("RETURN"),
        remap = false
    )
    private void getDirectSignalReturn(IBlockReader level, BlockPos pos, Direction side, CallbackInfoReturnable<Integer> ci){
        RedstoneForwarding.release(level);
    }
}
