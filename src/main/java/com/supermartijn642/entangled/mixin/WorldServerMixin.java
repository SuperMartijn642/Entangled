package com.supermartijn642.entangled.mixin;

import com.supermartijn642.entangled.RedstoneForwarding;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.ISaveHandler;
import net.minecraft.world.storage.WorldInfo;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(WorldServer.class)
public abstract class WorldServerMixin extends World {

    protected WorldServerMixin(ISaveHandler saveHandler, WorldInfo info, WorldProvider provider, Profiler profiler, boolean isClientSide){
        super(saveHandler, info, provider, profiler, isClientSide);
    }

    // The method isn't overridden in WorldServer, so it can't be injected into
    @Override
    public int getRedstonePower(BlockPos pos, EnumFacing side){
        int signal = super.getRedstonePower(pos, side);
        //noinspection DataFlowIssue
        return signal >= 15 ? signal : Math.max(signal, RedstoneForwarding.getSignal((WorldServer)(Object)this, pos, side));
    }
}
