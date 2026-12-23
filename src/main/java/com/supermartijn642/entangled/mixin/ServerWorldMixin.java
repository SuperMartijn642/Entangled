package com.supermartijn642.entangled.mixin;

import com.supermartijn642.entangled.RedstoneForwarding;
import net.minecraft.profiler.IProfiler;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.AbstractChunkProvider;
import net.minecraft.world.dimension.Dimension;
import net.minecraft.world.dimension.DimensionType;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.world.storage.WorldInfo;
import org.spongepowered.asm.mixin.Mixin;

import java.util.function.BiFunction;

@Mixin(ServerWorld.class)
public abstract class ServerWorldMixin extends World {

    protected ServerWorldMixin(WorldInfo info, DimensionType dimensionType, BiFunction<World,Dimension,AbstractChunkProvider> chunkSource, IProfiler profiler, boolean isClientSide){
        super(info, dimensionType, chunkSource, profiler, isClientSide);
    }

    // The method isn't overridden in ServerWorld, so it can't be injected into
    @Override
    public int getSignal(BlockPos pos, Direction side){
        int signal = super.getSignal(pos, side);
        //noinspection DataFlowIssue
        return signal >= 15 ? signal : Math.max(signal, RedstoneForwarding.getSignal((ServerWorld)(Object)this, pos, side));
    }
}
