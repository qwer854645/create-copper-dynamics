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
    public SmartItemDrainBlockEntity(BlockPos pos,BlockState state){super(CopperDynamics.SMART_ITEM_DRAIN_BE.get(),pos,state);}
    @Override public void addBehaviours(List<BlockEntityBehaviour> behaviours){
        super.addBehaviours(behaviours);
        behaviours.add(filtering=new FilteringBehaviour(this,new ValueBoxTransform.Sided(){
            @Override protected Vec3 getSouthLocation(){return new Vec3(.5,6.5/16d,16.01/16d);}
            @Override protected boolean isSideActive(BlockState state,Direction side){return side.getAxis().isHorizontal();}
            @Override public float getScale(){return .375f;}
        }).forFluids());
    }
    public boolean accepts(FluidStack fluid){
        var previous=CONTEXT.get();CONTEXT.remove();
        try{return !fluid.isEmpty()&&filtering.test(fluid);}
        finally{if(previous!=null)CONTEXT.set(previous);}
    }
    public boolean filtered(){return !filtering.getFilter().isEmpty();}
    @Override public void tick(){
        if(!dev.ccd.CCDFeatures.enabled(getBlockState()))return;
        var previous=CONTEXT.get();CONTEXT.set(this);
        try{super.tick();}finally{if(previous==null)CONTEXT.remove();else CONTEXT.set(previous);}
    }
}
