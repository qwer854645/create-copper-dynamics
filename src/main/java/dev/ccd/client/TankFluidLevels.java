package dev.ccd.client;

import java.util.ArrayList;
import java.util.List;
import net.createmod.catnip.animation.LerpedFloat;
import net.neoforged.neoforge.fluids.FluidStack;

/** Smooth cumulative boundaries rather than independent layer heights, preventing overlaps. */
final class TankFluidLevels {
    private List<FluidStack> identities=List.of();
    private final List<LerpedFloat> boundaries=new ArrayList<>();
    private long lastTick=Long.MIN_VALUE;
    float[] update(List<FluidStack> fluids,double capacity,long tick,float partialTicks){
        boolean reset=identities.size()!=fluids.size();
        if(!reset)for(int i=0;i<fluids.size();i++)
            if(!FluidStack.isSameFluidSameComponents(identities.get(i),fluids.get(i))){reset=true;break;}
        if(reset){
            identities=fluids.stream().map(f->f.copyWithAmount(1)).toList();boundaries.clear();
        }
        float[] result=new float[fluids.size()];long amount=0;float previous=0;
        for(int i=0;i<fluids.size();i++){
            amount+=fluids.get(i).getAmount();
            float target=(float)Math.min(1,amount/Math.max(1d,capacity));
            if(reset)boundaries.add(LerpedFloat.linear().startWithValue(target));
            var boundary=boundaries.get(i);boundary.chase(target,.25f,LerpedFloat.Chaser.EXP);
            if(lastTick!=tick)boundary.tickChaser();
            result[i]=Math.max(previous,Math.min(1,boundary.getValue(partialTicks)));previous=result[i];
        }
        lastTick=tick;return result;
    }
}
