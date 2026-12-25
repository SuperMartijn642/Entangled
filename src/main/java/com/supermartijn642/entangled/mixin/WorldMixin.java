package com.supermartijn642.entangled.mixin;

import com.supermartijn642.entangled.RedstoneForwarding;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(World.class)
public class WorldMixin {

    // The block state's signal isn't asked for solid blocks, so the world's method is injected into
    // There is no refmap, so both the development and the SRG method names are listed
    // @ModifyReturnValue can't be used: Forge 1.14 has no MixinExtras
    @Inject(
        method = {
            "getSignal(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/util/Direction;)I",
            "func_175651_c(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/util/Direction;)I"
        },
        at = @At("RETURN"),
        cancellable = true,
        remap = false
    )
    private void getSignal(BlockPos pos, Direction side, CallbackInfoReturnable<Integer> ci){
        int signal = ci.getReturnValue();
        //noinspection ConstantValue
        if(signal < 15 && (Object)this instanceof ServerWorld){
            //noinspection DataFlowIssue
            int forwardedSignal = RedstoneForwarding.getSignal((ServerWorld)(Object)this, pos, side);
            if(forwardedSignal > signal)
                ci.setReturnValue(forwardedSignal);
        }
    }
}
