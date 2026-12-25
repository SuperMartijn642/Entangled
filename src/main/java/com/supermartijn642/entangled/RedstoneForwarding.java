package com.supermartijn642.entangled;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import java.util.*;

public class RedstoneForwarding {

    private static final Map<ResourceKey<Level>,Long2ObjectOpenHashMap<Target>> TARGETS = new HashMap<>();
    private static final List<Target> UPDATES = new ArrayList<>();
    private static long lastGameTime = -1;
    /**
     * Number of ongoing reads which should not include forwarded signals, only used on the server thread
     */
    private static int suppressed = 0;

    /**
     * Powers the block at the given position until the end of the next tick. Must be called again every tick to keep the block powered.
     */
    public static void offer(ResourceKey<Level> dimension, BlockPos pos, int signal){
        Long2ObjectOpenHashMap<Target> targets = TARGETS.computeIfAbsent(dimension, d -> new Long2ObjectOpenHashMap<>());
        long key = pos.asLong();
        Target target = targets.get(key);
        if(target == null){
            target = new Target(dimension, pos);
            targets.put(key, target);
        }
        target.offered = Math.max(target.offered, signal);
    }

    public static int getSignal(ServerLevel level, BlockPos pos, Direction side){
        if(TARGETS.isEmpty() || !level.getServer().isSameThread() || suppressed > 0)
            return 0;
        Long2ObjectOpenHashMap<Target> targets = TARGETS.get(level.dimension());
        if(targets == null)
            return 0;
        // The given position is the neighbor, the block asking for the signal is on its opposite side
        Target target = targets.get(BlockPos.asLong(pos.getX() - side.getStepX(), pos.getY() - side.getStepY(), pos.getZ() - side.getStepZ()));
        return target == null ? 0 : target.signal;
    }

    /**
     * Leaves forwarded signals out of {@link #getSignal(ServerLevel, BlockPos, Direction)} until {@link #release(BlockGetter)} is called. Calls may be nested.
     */
    public static void suppress(BlockGetter level){
        if(!TARGETS.isEmpty() && isOnServerThread(level))
            suppressed++;
    }

    public static void release(BlockGetter level){
        if(suppressed > 0 && isOnServerThread(level))
            suppressed--;
    }

    private static boolean isOnServerThread(BlockGetter level){
        return level instanceof ServerLevel serverLevel && serverLevel.getServer().isSameThread();
    }

    public static void endTick(MinecraftServer server){
        // An exception in another mod's block may have skipped a release
        suppressed = 0;
        if(TARGETS.isEmpty())
            return;
        // Block entities don't get ticked whilst the game is frozen, so keep the signals as they are
        long gameTime = server.overworld().getGameTime();
        if(gameTime == lastGameTime)
            return;
        lastGameTime = gameTime;

        Iterator<Map.Entry<ResourceKey<Level>,Long2ObjectOpenHashMap<Target>>> dimensions = TARGETS.entrySet().iterator();
        while(dimensions.hasNext()){
            Map.Entry<ResourceKey<Level>,Long2ObjectOpenHashMap<Target>> dimension = dimensions.next();
            ServerLevel level = server.getLevel(dimension.getKey());
            if(level == null){
                dimensions.remove();
                continue;
            }
            Iterator<Target> targets = dimension.getValue().values().iterator();
            while(targets.hasNext()){
                Target target = targets.next();
                if(target.offered != target.signal){
                    target.signal = target.offered;
                    target.needsUpdate = true;
                }
                target.offered = 0;
                if(target.needsUpdate && canUpdate(level, target.pos)){
                    target.needsUpdate = false;
                    UPDATES.add(target);
                }
                if(target.signal == 0 && !target.needsUpdate)
                    targets.remove();
            }
            if(dimension.getValue().isEmpty())
                dimensions.remove();
        }

        // Send the updates last, as they may cause other blocks to change
        for(Target target : UPDATES)
            server.getLevel(target.dimension).neighborChanged(target.pos, Entangled.block, target.pos.below());
        UPDATES.clear();
    }

    private static boolean canUpdate(ServerLevel level, BlockPos pos){
        return level.getChunkSource().isPositionTicking(ChunkPos.asLong(pos)) && areNeighborsLoaded(level, pos);
    }

    /**
     * Checks two blocks in each direction, because solid neighbors check their own neighbors for a signal.
     */
    public static boolean areNeighborsLoaded(ServerLevel level, BlockPos pos){
        int minX = SectionPos.blockToSectionCoord(pos.getX() - 2), maxX = SectionPos.blockToSectionCoord(pos.getX() + 2);
        int minZ = SectionPos.blockToSectionCoord(pos.getZ() - 2), maxZ = SectionPos.blockToSectionCoord(pos.getZ() + 2);
        for(int x = minX; x <= maxX; x++){
            for(int z = minZ; z <= maxZ; z++){
                if(level.getChunkSource().getChunkNow(x, z) == null)
                    return false;
            }
        }
        return true;
    }

    public static void clear(){
        TARGETS.clear();
        UPDATES.clear();
        suppressed = 0;
        lastGameTime = -1;
    }

    private static class Target {

        private final ResourceKey<Level> dimension;
        private final BlockPos pos;
        /**
         * The signal the block currently receives
         */
        private int signal;
        /**
         * The highest signal offered since the end of the last tick
         */
        private int offered;
        private boolean needsUpdate;

        private Target(ResourceKey<Level> dimension, BlockPos pos){
            this.dimension = dimension;
            this.pos = pos;
        }
    }
}
