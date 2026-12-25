package com.supermartijn642.entangled.mixin;

import com.supermartijn642.entangled.RedstoneForwarding;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(World.class)
public class WorldMixin {

    // There is no refmap, so both the development and the SRG method names are listed
    // @ModifyReturnValue can't be used: MixinExtras isn't certain to be available on Forge 1.12
    @Inject(
        method = {
            "getRedstonePower(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/util/EnumFacing;)I",
            "func_175651_c(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/util/EnumFacing;)I"
        },
        at = @At("RETURN"),
        cancellable = true,
        remap = false
    )
    private void getRedstonePower(BlockPos pos, EnumFacing side, CallbackInfoReturnable<Integer> ci){
        int signal = ci.getReturnValue();
        //noinspection ConstantValue
        if(signal < 15 && (Object)this instanceof WorldServer){
            int forwardedSignal = RedstoneForwarding.getSignal((WorldServer)(Object)this, pos, side);
            if(forwardedSignal > signal)
                ci.setReturnValue(forwardedSignal);
        }
    }
}
