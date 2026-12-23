package com.supermartijn642.entangled.mixin;

import com.supermartijn642.entangled.RedstoneForwarding;
import net.minecraft.profiler.IProfiler;
import net.minecraft.util.Direction;
import net.minecraft.util.RegistryKey;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.DimensionType;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.world.storage.ISpawnWorldInfo;
import org.spongepowered.asm.mixin.Mixin;

import java.util.function.Supplier;

@Mixin(ServerWorld.class)
public abstract class ServerLevelMixin extends World {

    protected ServerLevelMixin(ISpawnWorldInfo levelData, RegistryKey<World> dimension, DimensionType dimensionType, Supplier<IProfiler> profiler, boolean isClientSide, boolean isDebug, long biomeZoomSeed){
        super(levelData, dimension, dimensionType, profiler, isClientSide, isDebug, biomeZoomSeed);
    }

    // The method isn't overridden in ServerWorld, so it can't be injected into
    @Override
    public int getSignal(BlockPos pos, Direction side){
        int signal = super.getSignal(pos, side);
        //noinspection DataFlowIssue
        return signal >= 15 ? signal : Math.max(signal, RedstoneForwarding.getSignal((ServerWorld)(Object)this, pos, side));
    }
}
