package dev.ccd.content;

import dev.ccd.CCDConfig;
import dev.ccd.CopperDynamics;
import net.minecraft.core.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.fluids.FluidStack;

public final class AtomizerDiffuserBlockEntity extends SprinklerBlockEntity {
    public AtomizerDiffuserBlockEntity(BlockPos pos,BlockState state){super(CopperDynamics.ATOMIZER_DIFFUSER_BE.get(),pos,state);}
    @Override public void addBehaviours(java.util.List<com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour> behaviours){}
    @Override public Direction direction(){return getBlockState().getValue(AtomizerDiffuserBlock.FACING);}
    public FluidAtomizerBlockEntity source(){
        return level!=null&&level.hasChunkAt(worldPosition.relative(direction().getOpposite()))
            &&level.getBlockEntity(worldPosition.relative(direction().getOpposite())) instanceof FluidAtomizerBlockEntity source
            &&source.getAirflowOriginSide()==direction()?source:null;
    }
    public static int odd(int value){return value%2==0?value+1:value;}
    public double scale(){var source=source();return source==null?0:Math.min(1,Math.abs(source.getSpeed())/(double)Math.max(1,com.simibubi.create.infrastructure.config.AllConfigs.server().kinetics.fanRotationArgmax.get()));}
    private int scaled(int value){return Math.max(1,2*(int)Math.round((odd(value)-1)*scale()/2)+1);}
    public int width(){return scaled(CCDConfig.DIFFUSER_WIDTH.get());}
    public int height(){return scaled(CCDConfig.DIFFUSER_HEIGHT.get());}
    @Override public int reach(){return scale()==0?0:Math.max(1,(int)Math.round(odd(CCDConfig.DIFFUSER_DEPTH.get())*scale()));}
    private int spread(int distance,int size){return (size-1)/2;}
    @Override public int layerRadius(int distance){return Math.max(spread(distance,width()),spread(distance,height()));}
    @Override protected Vec3 transverse(double x,double z){
        return switch(direction().getAxis()){
            case Y->new Vec3(x,0,z);case Z->new Vec3(x,z,0);case X->new Vec3(0,z,x);
        };
    }
    @Override public BlockPos targetAt(int distance,int x,int z){return worldPosition.relative(direction(),distance).offset(BlockPos.containing(transverse(x,z)));}
    @Override public AABB layerBounds(int distance){
        var center=targetAt(distance,0,0);var delta=transverse(spread(distance,width()),spread(distance,height()));
        return new AABB(center.offset(BlockPos.containing(delta.scale(-1)))).minmax(new AABB(center.offset(BlockPos.containing(delta))));
    }
    @Override public AABB coverageBounds(){return reach()==0?new AABB(worldPosition):layerBounds(1).minmax(layerBounds(reach()));}
    @Override public boolean covered(BlockPos target){
        if(level==null||reach()==0)return false;
        var delta=target.subtract(worldPosition);var d=direction();int distance=delta.getX()*d.getStepX()+delta.getY()*d.getStepY()+delta.getZ()*d.getStepZ();
        if(distance<1||distance>reach()||!layerBounds(distance).contains(Vec3.atCenterOf(target)))return false;
        var start=Vec3.atCenterOf(worldPosition);var end=Vec3.atCenterOf(target);int steps=(int)Math.ceil(start.distanceTo(end)*16);
        var space=dev.ccd.compat.SableIrrigation.space(level,worldPosition);
        var endWorld=dev.ccd.compat.SableIrrigation.toWorld(space,end);
        var endpoints=dev.ccd.compat.SableIrrigation.blocksAt(level,endWorld,space);
        for(int i=1;i<steps;i++){
            var pos=BlockPos.containing(start.lerp(end,i/(double)steps));
            if(!pos.equals(worldPosition)&&!pos.equals(target)&&(!level.hasChunkAt(pos)||level.getBlockState(pos).canOcclude()))return false;
            if(space!=null)for(var actual:dev.ccd.compat.SableIrrigation.blocksAt(level,
                dev.ccd.compat.SableIrrigation.toWorld(space,start.lerp(end,i/(double)steps)),space))
                if(!actual.equals(worldPosition)&&!endpoints.contains(actual)&&level.hasChunkAt(actual)&&level.getBlockState(actual).canOcclude())return false;
        }
        return true;
    }
    @Override protected FluidStack sprayFluid(){var source=source();return source==null?FluidStack.EMPTY:source.displayFluid();}
    @Override protected boolean canSpray(){var source=source();return source!=null&&source.getSpeed()!=0&&!source.isOverStressed()
        &&dev.ccd.CCDFeatures.enabled(source.getBlockState())&&!level.hasNeighborSignal(source.getBlockPos())
        &&(supported(sprayFluid())||dev.ccd.atomizing.AtomizingRules.select(level,sprayFluid())!=null
            ||dev.ccd.atomizing.IrrigationRules.hasRules(level,sprayFluid()))&&source.payDiffuserFluid();}
    @Override public boolean addToGoggleTooltip(java.util.List<net.minecraft.network.chat.Component> tooltip,boolean sneaking){
        var fluid=sprayFluid();if(!fluid.isEmpty())dev.ccd.CCDTooltip.line(tooltip,"ccd.diffuser.range",width(),height(),reach());return !fluid.isEmpty();
    }
}
