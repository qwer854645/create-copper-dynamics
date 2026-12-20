package dev.ccd.content;

import com.simibubi.create.content.fluids.drain.ItemDrainBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import dev.ccd.CopperDynamics;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;

/** Native drain transport and storage, selecting emptying operations by output fluid. */
public final class SmartItemDrainBlockEntity extends ItemDrainBlockEntity {
    public static final ThreadLocal<SmartItemDrainBlockEntity> CONTEXT=new ThreadLocal<>();
    private FilteringBehaviour filtering;
    private com.simibubi.create.foundation.fluid.SmartFluidTank processingDestination;
    public static final int TANKS=3, CAPACITY=1500;
    public com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour storage(){return ((dev.ccd.mixin.ItemDrainAccessor)(Object)this).ccd$internalTank();}
    public SmartItemDrainBlockEntity(BlockPos pos,BlockState state){super(CopperDynamics.SMART_ITEM_DRAIN_BE.get(),pos,state);}
    @Override public void addBehaviours(List<BlockEntityBehaviour> behaviours){
        super.addBehaviours(behaviours);
        var old=storage();behaviours.remove(old);
        var replacement=new com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour(
            com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour.TYPE,this,TANKS,CAPACITY,false)
            .allowExtraction().forbidInsertion();
        ((dev.ccd.mixin.ItemDrainAccessor)(Object)this).ccd$internalTank(replacement);behaviours.add(replacement);
        behaviours.add(filtering=new FilteringBehaviour(this,new ValueBoxTransform.Sided(){
            // Native value-box rendering offsets flat items outward; inset its anchor to keep the icon flush.
            @Override protected Vec3 getSouthLocation(){return new Vec3(.5,6.5/16d,15.5/16d);}
            @Override protected boolean isSideActive(BlockState state,Direction side){return side.getAxis().isHorizontal();}
            @Override public float getScale(){return .375f;}
        }).forFluids());
    }
    public boolean accepts(FluidStack fluid){
        var previous=CONTEXT.get();CONTEXT.remove();
        try{return !fluid.isEmpty()&&filtering.test(fluid)&&destination(fluid)!=null;}
        finally{if(previous!=null)CONTEXT.set(previous);}
    }
    public boolean filtered(){return !filtering.getFilter().isEmpty();}
    @Override protected void read(net.minecraft.nbt.CompoundTag tag,net.minecraft.core.HolderLookup.Provider registries,boolean packet){
        // Native tank lists restore by index; clear extra slots when loading an older single-slot save.
        var probe=new net.minecraft.nbt.CompoundTag();storage().write(probe,registries,false);
        for(var key:probe.getAllKeys())if(probe.get(key) instanceof net.minecraft.nbt.ListTag){
            int savedCount=tag.getList(key,10).size();
            for(int i=savedCount;i<storage().getTanks().length;i++)
                ((dev.ccd.mixin.DrainTankSegmentAccessor)(Object)storage().getTanks()[i]).ccd$tank().setFluid(FluidStack.EMPTY);
        }
        super.read(tag,registries,packet);
    }
    public net.neoforged.neoforge.fluids.capability.IFluidHandler exposedFluids(){
        return new net.neoforged.neoforge.fluids.capability.IFluidHandler(){
            private net.neoforged.neoforge.fluids.capability.IFluidHandler delegate(){return storage().getCapability();}
            @Override public int getTanks(){return delegate().getTanks();}
            @Override public FluidStack getFluidInTank(int tank){return delegate().getFluidInTank(tank);}
            @Override public int getTankCapacity(int tank){return delegate().getTankCapacity(tank);}
            @Override public boolean isFluidValid(int tank,FluidStack fluid){return delegate().isFluidValid(tank,fluid);}
            @Override public int fill(FluidStack fluid,FluidAction action){
                if(!handheldExchange||!accepts(fluid))return 0;
                return destination(fluid).fill(fluid,action);
            }
            @Override public FluidStack drain(FluidStack fluid,FluidAction action){return delegate().drain(fluid,action);}
            @Override public FluidStack drain(int amount,FluidAction action){return delegate().drain(amount,action);}
        };
    }
    private boolean handheldExchange;
    public boolean exchange(net.minecraft.world.entity.player.Player player,net.minecraft.world.InteractionHand hand,net.minecraft.world.item.ItemStack stack){
        handheldExchange=true;
        try{return com.simibubi.create.foundation.fluid.FluidHelper.tryEmptyItemIntoBE(level,player,hand,stack,this)
            ||com.simibubi.create.foundation.fluid.FluidHelper.tryFillItemFromBE(level,player,hand,stack,this);}
        finally{handheldExchange=false;}
    }
    public com.simibubi.create.foundation.fluid.SmartFluidTank destination(FluidStack fluid){
        com.simibubi.create.foundation.fluid.SmartFluidTank empty=null;
        for(var segment:storage().getTanks()){
            var tank=((dev.ccd.mixin.DrainTankSegmentAccessor)(Object)segment).ccd$tank();
            if(tank.isEmpty()){if(empty==null&&fluid.getAmount()<=tank.getCapacity())empty=tank;}
            else if(FluidStack.isSameFluidSameComponents(tank.getFluid(),fluid))
                return tank.getCapacity()-tank.getFluidAmount()>=fluid.getAmount()?tank:null;
        }
        return empty;
    }
    public com.simibubi.create.foundation.fluid.SmartFluidTank processingTank(){
        return processingDestination==null?storage().getPrimaryHandler():processingDestination;
    }
    @Override protected boolean continueProcessing(){
        var fluid=SmartDrainEmptying.empty(level,getHeldItemStack(),true,this).getFirst();
        if(processingTicks>=5&&fluid.isEmpty())return false;
        processingDestination=fluid.isEmpty()?null:destination(fluid);
        try{return super.continueProcessing();}finally{processingDestination=null;}
    }
    @Override public void tick(){
        if(!dev.ccd.CCDFeatures.enabled(getBlockState()))return;
        var previous=CONTEXT.get();CONTEXT.set(this);
        try{super.tick();}finally{if(previous==null)CONTEXT.remove();else CONTEXT.set(previous);}
    }
}
