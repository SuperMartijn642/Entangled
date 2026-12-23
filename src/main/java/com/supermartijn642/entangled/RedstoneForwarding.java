package com.supermartijn642.entangled;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import java.util.*;

public class RedstoneForwarding {

    private static final Map<Integer,Long2ObjectOpenHashMap<Target>> TARGETS = new HashMap<>();
    private static final List<Target> UPDATES = new ArrayList<>();
    private static long lastGameTime = -1;

    /**
     * Powers the block at the given position until the end of the next tick. Must be called again every tick to keep the block powered.
     */
    public static void offer(int dimension, BlockPos pos, int signal){
        Long2ObjectOpenHashMap<Target> targets = TARGETS.computeIfAbsent(dimension, d -> new Long2ObjectOpenHashMap<>());
        long key = pos.toLong();
        Target target = targets.get(key);
        if(target == null){
            target = new Target(dimension, pos);
            targets.put(key, target);
        }
        target.offered = Math.max(target.offered, signal);
    }

    public static int getSignal(WorldServer level, BlockPos pos, EnumFacing side){
        if(TARGETS.isEmpty() || !level.getMinecraftServer().isCallingFromMinecraftThread())
            return 0;
        Long2ObjectOpenHashMap<Target> targets = TARGETS.get(level.provider.getDimension());
        if(targets == null)
            return 0;
        // The given position is the neighbor, the block asking for the signal is on its opposite side
        Target target = targets.get(pos.offset(side.getOpposite()).toLong());
        return target == null ? 0 : target.signal;
    }

    public static void endTick(MinecraftServer server){
        if(TARGETS.isEmpty())
            return;
        // Block entities don't get ticked whilst the game is frozen, so keep the signals as they are
        long gameTime = DimensionManager.getWorld(0).getTotalWorldTime();
        if(gameTime == lastGameTime)
            return;
        lastGameTime = gameTime;

        Iterator<Map.Entry<Integer,Long2ObjectOpenHashMap<Target>>> dimensions = TARGETS.entrySet().iterator();
        while(dimensions.hasNext()){
            Map.Entry<Integer,Long2ObjectOpenHashMap<Target>> dimension = dimensions.next();
            // Don't use the server's getter, as that loads the dimension
            WorldServer level = DimensionManager.getWorld(dimension.getKey());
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
            DimensionManager.getWorld(target.dimension).neighborChanged(target.pos, Entangled.block, target.pos.down());
        UPDATES.clear();
    }

    private static boolean canUpdate(WorldServer level, BlockPos pos){
        return areNeighborsLoaded(level, pos);
    }

    /**
     * Checks two blocks in each direction, because solid neighbors check their own neighbors for a signal.
     */
    public static boolean areNeighborsLoaded(WorldServer level, BlockPos pos){
        int minX = (pos.getX() - 2) >> 4, maxX = (pos.getX() + 2) >> 4;
        int minZ = (pos.getZ() - 2) >> 4, maxZ = (pos.getZ() + 2) >> 4;
        for(int x = minX; x <= maxX; x++){
            for(int z = minZ; z <= maxZ; z++){
                if(!level.getChunkProvider().chunkExists(x, z))
                    return false;
            }
        }
        return true;
    }

    public static void clear(){
        TARGETS.clear();
        UPDATES.clear();
        lastGameTime = -1;
    }

    private static class Target {

        private final int dimension;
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

        private Target(int dimension, BlockPos pos){
            this.dimension = dimension;
            this.pos = pos;
        }
    }
}
