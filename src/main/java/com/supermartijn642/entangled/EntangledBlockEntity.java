package com.supermartijn642.entangled;

import com.refinedmods.refinedstorage.capability.NetworkNodeProxyCapability;
import com.supermartijn642.core.CommonUtils;
import com.supermartijn642.core.block.BaseBlockEntity;
import com.supermartijn642.core.block.TickableBlockEntity;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ITag;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.RegistryKey;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.SectionPos;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.World;
import net.minecraft.world.chunk.AbstractChunkProvider;
import net.minecraft.world.server.ServerChunkProvider;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.common.util.LazyOptional;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Created 2/6/2020 by SuperMartijn642
 */
public class EntangledBlockEntity extends BaseBlockEntity implements TickableBlockEntity {

    public static final ITag.INamedTag<Block> BLACKLISTED_BLOCKS = BlockTags.createOptional(new ResourceLocation("entangled", "invalid_targets"));

    /**
     * Whether the block is bound to a position
     */
    private boolean bound = false;
    /**
     * Whether the block at the bound position is valid
     */
    private boolean valid = false;
    private boolean revalidate = false;
    private BlockPos boundPos;
    private RegistryKey<World> boundDimension;
    private BlockState boundBlockState;
    private TileEntity boundBlockEntity;
    private final int[] redstoneSignal = new int[]{0, 0, 0, 0, 0, 0};
    private final int[] directRedstoneSignal = new int[]{0, 0, 0, 0, 0, 0};
    private int analogOutputSignal = -1;
    /**
     * Last read redstone signal from the neighbors, only read again when a neighbor changed
     */
    private int inputSignal = 0;
    private boolean inputSignalChanged = true;
    // Surrounding blocks get updated in the next tick, as the bound block data may be updated in the middle of another mod's capability query
    private boolean boundDataChanged = false;
    private boolean boundEntityUnloaded = false;
    // Make sure we don't get in infinite loop when entangled blocks are linked to each other
    private int callDepth = 0;
    /**
     * Capabilities neighbors asked for and whether the bound block had them, such that neighbors can be notified when that changes
     */
    private final Map<Capability<?>,Map<Direction,Boolean>> queriedCapabilities = new HashMap<>();
    private int capabilityCheckCooldown = 0;

    public EntangledBlockEntity(){
        super(Entangled.tile);
    }

    private void updateBoundBlockData(boolean forceLoad){
        if(this.level == null || !this.bound || this.boundPos == null)
            return;

        AbstractChunkProvider chunkSource = this.level.getChunkSource();
        if(chunkSource instanceof ServerChunkProvider && ((ServerChunkProvider)chunkSource).mainThread != Thread.currentThread())
            return;

        World level = this.getBoundDimension();
        if(level != null && (forceLoad || this.isBoundChunkLoaded(level))){
            // Get the block and entity
            BlockState state = level.getBlockState(this.boundPos);
            TileEntity entity = level.getBlockEntity(this.boundPos);
            // Check redstone stuff
            int analogOutputSignal = state.hasAnalogOutputSignal() ?
                state.getAnalogOutputSignal(level, this.boundPos) : 0;
            boolean signalChanged = false;
            for(Direction direction : Direction.values()){
                int redstoneSignal = this.readBoundSignal(level, state, direction);
                int directRedstoneSignal = state.getDirectSignal(level, this.boundPos, direction);
                if(redstoneSignal != this.redstoneSignal[direction.get3DDataValue()]
                    || directRedstoneSignal != this.directRedstoneSignal[direction.get3DDataValue()]){
                    signalChanged = true;
                    this.redstoneSignal[direction.get3DDataValue()] = redstoneSignal;
                    this.directRedstoneSignal[direction.get3DDataValue()] = directRedstoneSignal;
                }
            }

            // Check if anything changed
            if(state != this.boundBlockState || entity != this.boundBlockEntity || analogOutputSignal != this.analogOutputSignal || signalChanged){
                this.boundBlockState = state;
                this.boundBlockEntity = entity;
                this.analogOutputSignal = analogOutputSignal;
                if(!this.level.isClientSide)
                    this.valid = this.isValidBlock(state);
                this.boundDataChanged = true;
            }
        }else if(this.boundBlockEntity != null){
            // The entity has already been saved when its chunk is unloaded, so it can't be used anymore
            this.boundBlockEntity = null;
            this.boundEntityUnloaded = true;
        }
    }

    private boolean isBoundChunkLoaded(World level){
        return level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(this.boundPos.getX()), SectionPos.blockToSectionCoord(this.boundPos.getZ())) != null;
    }

    private boolean isBoundBlockEntityOutdated(){
        if(this.boundBlockEntity == null)
            return this.boundBlockState == null || this.boundBlockState.hasTileEntity();
        if(this.boundBlockEntity.isRemoved())
            return true;
        World level = this.getBoundDimension();
        return level == null || !this.isBoundChunkLoaded(level) || level.getBlockEntity(this.boundPos) != this.boundBlockEntity;
    }

    @Override
    public void update(){
        boolean forceLoad = !this.level.isClientSide && this.boundBlockState == null;
        this.updateBoundBlockData(forceLoad);
        // Update the surrounding blocks
        if(this.boundDataChanged){
            this.boundDataChanged = false;
            this.boundEntityUnloaded = false;
            this.updateStateAndNeighbors();
            this.dataChanged();
        }else if(this.boundEntityUnloaded){
            this.boundEntityUnloaded = false;
            this.notifyLoadedNeighbors();
        }
        if(!this.level.isClientSide)
            this.checkQueriedCapabilities();
        if(!this.level.isClientSide && this.revalidate){
            if(this.bound){
                this.valid = this.boundBlockState != null && this.isValidBlock(this.boundBlockState);
                this.updateStateAndNeighbors();
            }
            this.revalidate = false;
        }
        if(!this.level.isClientSide && EntangledConfig.forwardRedstone.get())
            this.forwardRedstoneSignal();
    }

    private void forwardRedstoneSignal(){
        if(!this.isBoundAndValid() || this.boundBlockState == null || this.boundBlockState.isSignalSource())
            return;
        if(this.inputSignalChanged && RedstoneForwarding.areNeighborsLoaded((ServerWorld)this.level, this.worldPosition)){
            this.inputSignalChanged = false;
            this.inputSignal = this.level.getBestNeighborSignal(this.worldPosition);
        }
        if(this.inputSignal > 0)
            RedstoneForwarding.offer(this.boundDimension, this.boundPos, this.inputSignal);
    }

    public void markInputSignalChanged(){
        this.inputSignalChanged = true;
    }

    private boolean isValidBlock(BlockState state){
        return EntangledConfig.useWhitelist.get() == state.is(BLACKLISTED_BLOCKS);
    }

    public boolean isBound(){
        return this.bound;
    }

    public boolean isBoundAndValid(){
        return this.bound && this.valid;
    }

    @Nullable
    public BlockPos getBoundBlockPos(){
        return this.boundPos;
    }

    public RegistryKey<World> getBoundDimensionIdentifier(){
        return this.boundDimension;
    }

    public BlockState getBoundBlockState(){
        return this.boundBlockState;
    }

    private boolean isValidCapability(Capability<?> capability){
        return !CommonUtils.isModLoaded("refinedstorage") || capability != NetworkNodeProxyCapability.NETWORK_NODE_PROXY_CAPABILITY;
    }

    @Nonnull
    @Override
    public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> capability){
        if(!this.isValidCapability(capability))
            return LazyOptional.empty();
        if(this.isBoundAndValid() && this.callDepth < 10){
            if(this.isBoundBlockEntityOutdated())
                this.updateBoundBlockData(false);
            // Updating the data may have made the bound block invalid
            if(this.isBoundAndValid() && this.boundBlockEntity != null && !this.boundBlockEntity.isRemoved()){
                this.callDepth++;
                LazyOptional<T> value = this.boundBlockEntity.getCapability(capability);
                this.callDepth--;
                return value;
            }
        }
        return LazyOptional.empty();
    }

    @Nonnull
    @Override
    public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> capability, @Nullable Direction facing){
        if(!this.isValidCapability(capability))
            return LazyOptional.empty();
        if(this.isBoundAndValid() && this.callDepth < 10){
            if(this.isBoundBlockEntityOutdated())
                this.updateBoundBlockData(false);
            // Updating the data may have made the bound block invalid
            if(this.isBoundAndValid() && this.boundBlockEntity != null && !this.boundBlockEntity.isRemoved()){
                this.callDepth++;
                LazyOptional<T> value = this.boundBlockEntity.getCapability(capability, facing);
                this.callDepth--;
                this.rememberQueriedCapability(capability, facing, value.isPresent());
                return value;
            }
            this.rememberQueriedCapability(capability, facing, false);
        }
        return LazyOptional.empty();
    }

    private void rememberQueriedCapability(Capability<?> capability, @Nullable Direction side, boolean present){
        if(this.level != null && !this.level.isClientSide)
            this.queriedCapabilities.computeIfAbsent(capability, c -> new HashMap<>()).put(side, present);
    }

    private void checkQueriedCapabilities(){
        if(--this.capabilityCheckCooldown > 0)
            return;
        this.capabilityCheckCooldown = 20;
        if(this.queriedCapabilities.isEmpty() || !this.isBoundAndValid() || this.boundBlockEntity == null || this.boundBlockEntity.isRemoved() || this.callDepth >= 10)
            return;
        boolean changed = false;
        this.callDepth++;
        for(Map.Entry<Capability<?>,Map<Direction,Boolean>> capability : this.queriedCapabilities.entrySet()){
            for(Map.Entry<Direction,Boolean> side : capability.getValue().entrySet()){
                boolean present = this.boundBlockEntity.getCapability(capability.getKey(), side.getKey()).isPresent();
                if(present != side.getValue()){
                    side.setValue(present);
                    changed = true;
                }
            }
        }
        this.callDepth--;
        // Neighbors such as pipes check the capabilities again when notified
        if(changed){
            this.level.updateNeighbourForOutputSignal(this.worldPosition, this.getBlockState().getBlock());
            this.level.updateNeighborsAt(this.worldPosition, this.getBlockState().getBlock());
        }
    }

    public void bind(BlockPos pos, ResourceLocation dimension){
        this.bound = true;
        this.valid = true;
        this.boundPos = new BlockPos(pos);
        this.boundDimension = RegistryKey.create(Registry.DIMENSION_REGISTRY, dimension);
        this.boundBlockState = null;
        this.boundBlockEntity = null;
        Arrays.fill(this.redstoneSignal, 0);
        Arrays.fill(this.directRedstoneSignal, 0);
        this.analogOutputSignal = 0;
        this.queriedCapabilities.clear();
        this.boundDataChanged = false;
        this.boundEntityUnloaded = false;
        this.updateStateAndNeighbors();
        this.dataChanged();
    }

    public void unbind(){
        this.bound = false;
        this.valid = true;
        this.boundPos = null;
        this.boundDimension = null;
        this.boundBlockState = null;
        this.boundBlockEntity = null;
        this.queriedCapabilities.clear();
        this.boundDataChanged = false;
        this.boundEntityUnloaded = false;
        this.updateStateAndNeighbors();
        this.dataChanged();
    }

    private void updateStateAndNeighbors(){
        if(this.level.isClientSide)
            return;
        EntangledBlock.State properState = this.bound && this.valid ? EntangledBlock.State.BOUND_VALID : this.bound ? EntangledBlock.State.BOUND_INVALID : EntangledBlock.State.UNBOUND;
        if(this.getBlockState().getValue(EntangledBlock.STATE_PROPERTY) != properState)
            this.level.setBlockAndUpdate(this.worldPosition, this.getBlockState().setValue(EntangledBlock.STATE_PROPERTY, properState));
        else{
            this.level.updateNeighbourForOutputSignal(this.worldPosition, this.getBlockState().getBlock());
            this.level.updateNeighborsAt(this.getBlockPos(), this.getBlockState().getBlock());
        }
    }

    private void notifyLoadedNeighbors(){
        if(this.level.isClientSide)
            return;
        // Neighbors may be in the unloaded chunk, notifying those would load it again
        for(Direction direction : Direction.values()){
            BlockPos neighborPos = this.worldPosition.relative(direction);
            if(this.level.isLoaded(neighborPos))
                this.level.neighborChanged(neighborPos, this.getBlockState().getBlock(), this.worldPosition);
        }
    }

    private World getBoundDimension(){
        if(!this.isBound() || this.boundDimension == null)
            return null;
        return this.level.isClientSide ?
            this.level.dimension() == this.boundDimension ? this.level : null :
            this.level.getServer().getLevel(this.boundDimension);
    }

    private boolean isTargetLoaded(){
        if(this.level.isClientSide || !this.isBound())
            return false;
        World level = this.level.dimension() == this.boundDimension ?
            this.level : this.level.getServer().getLevel(this.boundDimension);
        return level != null && level.isLoaded(this.boundPos);
    }

    // Signals forwarded to blocks next to the bound block are not part of the bound block's own signal
    private int readBoundSignal(World level, BlockState state, Direction side){
        RedstoneForwarding.suppress(level);
        try{
            return state.getSignal(level, this.boundPos, side);
        }finally{
            RedstoneForwarding.release(level);
        }
    }

    public int getRedstoneSignal(Direction side){
        if(!this.isBoundAndValid())
            return 0;
        if(this.isTargetLoaded() && this.callDepth < 10){
            this.callDepth++;
            World level = this.getBoundDimension();
            this.redstoneSignal[side.get3DDataValue()] = this.readBoundSignal(level, level.getBlockState(this.boundPos), side);
            this.callDepth--;
            return Math.max(this.redstoneSignal[side.get3DDataValue()], 0);
        }
        return Math.max(this.redstoneSignal[side.get3DDataValue()], 0);
    }

    public int getDirectRedstoneSignal(Direction side){
        if(!this.isBoundAndValid())
            return 0;
        if(this.isTargetLoaded() && this.callDepth < 10){
            this.callDepth++;
            World level = this.getBoundDimension();
            this.directRedstoneSignal[side.get3DDataValue()] = level.getBlockState(this.boundPos).getDirectSignal(level, this.boundPos, side);
            this.callDepth--;
            return Math.max(this.directRedstoneSignal[side.get3DDataValue()], 0);
        }
        return Math.max(this.directRedstoneSignal[side.get3DDataValue()], 0);
    }

    public int getAnalogOutputSignal(){
        if(!this.isBoundAndValid())
            return 0;
        if(this.isTargetLoaded() && this.callDepth < 10){
            this.callDepth++;
            World level = this.getBoundDimension();
            this.analogOutputSignal = level.getBlockState(this.boundPos).getAnalogOutputSignal(level, this.boundPos);
            this.callDepth--;
            return Math.max(this.analogOutputSignal, 0);
        }
        return Math.max(this.analogOutputSignal, 0);
    }

    @Override
    public void load(BlockState state, CompoundNBT compound){
        if(compound.contains("bound")){ // Saved on an older version
            CompoundNBT data = new CompoundNBT();
            data.putBoolean("bound", compound.getBoolean("bound"));
            data.putInt("boundx", compound.getInt("boundx"));
            data.putInt("boundy", compound.getInt("boundy"));
            data.putInt("boundz", compound.getInt("boundz"));
            data.putString("dimension", compound.getString("dimension"));
            compound.put("data", data);
        }
        super.load(state, compound);
    }

    @Override
    protected CompoundNBT writeData(){
        CompoundNBT compound = new CompoundNBT();
        if(this.bound){
            compound.putBoolean("bound", true);
            compound.putBoolean("valid", this.valid);
            compound.putInt("boundx", this.boundPos.getX());
            compound.putInt("boundy", this.boundPos.getY());
            compound.putInt("boundz", this.boundPos.getZ());
            compound.putString("dimension", this.boundDimension.location().toString());
            compound.putInt("blockstate", Block.getId(this.boundBlockState));
            for(Direction direction : Direction.values()){
                int index = direction.get3DDataValue();
                compound.putInt("redstoneSignal" + index, this.redstoneSignal[index]);
                compound.putInt("directRedstoneSignal" + index, this.directRedstoneSignal[index]);
            }
            compound.putInt("analogOutputSignal", this.analogOutputSignal);
        }
        return compound;
    }

    @Override
    protected void readData(CompoundNBT compound){
        this.bound = compound.getBoolean("bound");
        if(this.bound){
            this.valid = !compound.contains("valid", Constants.NBT.TAG_BYTE) || compound.getBoolean("valid");
            this.revalidate = true;
            this.boundPos = new BlockPos(compound.getInt("boundx"), compound.getInt("boundy"), compound.getInt("boundz"));
            this.boundDimension = RegistryKey.create(Registry.DIMENSION_REGISTRY, new ResourceLocation(compound.getString("dimension")));
            this.boundBlockState = Block.stateById(compound.getInt("blockstate"));
            for(Direction direction : Direction.values()){
                int index = direction.get3DDataValue();
                this.redstoneSignal[index] = compound.getInt("redstoneSignal" + index);
                this.directRedstoneSignal[index] = compound.getInt("directRedstoneSignal" + index);
            }
            this.analogOutputSignal = compound.getInt("analogOutputSignal");
            // Clear bound block entity if it does not match the read dimension or position
            if(this.boundBlockEntity != null && (this.boundBlockEntity.isRemoved()
                || !this.boundBlockEntity.hasLevel()
                || !this.boundPos.equals(this.boundBlockEntity.getBlockPos())
                || !this.boundDimension.equals(this.boundBlockEntity.getLevel().dimension())))
                this.boundBlockEntity = null;
        }
    }
}
