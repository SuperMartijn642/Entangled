package com.supermartijn642.entangled.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.supermartijn642.entangled.RedstoneForwarding;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.BlockStateBase.class)
public class BlockStateBaseMixin {

    // Both the development and the SRG method names are listed, so no refmap is needed
    @ModifyReturnValue(
        method = {
            "getSignal(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)I",
            "m_60746_(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)I"
        },
        at = @At("RETURN"),
        remap = false
    )
    private int getSignal(int signal, BlockGetter level, BlockPos pos, Direction side){
        return signal < 15 && level instanceof ServerLevel serverLevel ?
            Math.max(signal, RedstoneForwarding.getSignal(serverLevel, pos, side)) : signal;
    }

    // Many blocks use their regular signal as direct signal, which should not include the forwarded signal
    @Inject(
        method = {
            "getDirectSignal(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)I",
            "m_60775_(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)I"
        },
        at = @At("HEAD"),
        remap = false
    )
    private void getDirectSignalHead(BlockGetter level, BlockPos pos, Direction side, CallbackInfoReturnable<Integer> ci){
        RedstoneForwarding.suppress(level);
    }

    @Inject(
        method = {
            "getDirectSignal(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)I",
            "m_60775_(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)I"
        },
        at = @At("RETURN"),
        remap = false
    )
    private void getDirectSignalReturn(BlockGetter level, BlockPos pos, Direction side, CallbackInfoReturnable<Integer> ci){
        RedstoneForwarding.release(level);
    }
}
