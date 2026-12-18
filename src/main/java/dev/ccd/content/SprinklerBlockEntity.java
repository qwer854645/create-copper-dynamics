package dev.ccd.content;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.fluid.SmartFluidTank;
import dev.ccd.CopperDynamics;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Continuous area application: fluid costs depend on running time, never on target count. */
public class SprinklerBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
    private static final Map<net.minecraft.world.level.Level,Map<BlockPos,Long>> FERTILIZED=new WeakHashMap<>();
    private static final Map<net.minecraft.world.level.Level,Set<BlockPos>> IRRIGATORS=new WeakHashMap<>();
    public static boolean isIrrigated(net.minecraft.world.level.LevelReader world,BlockPos target){
        if(!(world instanceof net.minecraft.world.level.Level level))return false;
        var positions=IRRIGATORS.get(level);if(positions==null)return false;
        var iterator=positions.iterator();
        while(iterator.hasNext()){
            var pos=iterator.next();
            if(!level.hasChunkAt(pos)){iterator.remove();continue;}
            if(!(level.getBlockEntity(pos) instanceof SprinklerBlockEntity sprinkler)||sprinkler.isRemoved()){iterator.remove();continue;}
            if(sprinkler.irrigates(target))return true;
        }
        return false;
    }
    public static final int CAPACITY=1000, RADIUS=6, DEPTH=8, COST_PER_SECOND=20;
    private com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour range;
    private final Map<UUID,Integer> entityExposure=new HashMap<>();
    private boolean fluidSync;
    private boolean spraying;
    public final SmartFluidTank tank=new SmartFluidTank(CAPACITY, fluid->{setChanged();fluidSync=true;}) {
        @Override public boolean isFluidValid(FluidStack fluid) { return supported(fluid); }
    };
    private final Map<BlockPos,Integer> plantExposure=new HashMap<>();
    private FluidStack previous=FluidStack.EMPTY;
    private int runningTicks;
    private long lastSpray=Long.MIN_VALUE;
    private Direction previousDirection;
    public SprinklerBlockEntity(BlockPos pos, BlockState state) { super(CopperDynamics.SPRINKLER_BE.get(),pos,state); }
    protected SprinklerBlockEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type,BlockPos pos,BlockState state){super(type,pos,state);}
    protected FluidStack sprayFluid(){return tank.getFluid().copy();}
    protected boolean canSpray(){return !tank.isEmpty();}
    protected void consumeSpray(){tank.drain(1,IFluidHandler.FluidAction.EXECUTE);}
    public BlockPos targetAt(int distance,int x,int z){return worldPosition.offset(x,0,z).relative(direction(),distance);}
    protected net.minecraft.world.phys.Vec3 transverse(double x,double z){
        return direction().getAxis().isVertical()?new net.minecraft.world.phys.Vec3(x,0,z):SprinklerBlock.orient(new net.minecraft.world.phys.Vec3(x,0,z),direction());
    }
    @Override public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        range=new com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour(
            Component.translatable("ccd.sprinkler.range"),this,new com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform.Sided(){
                @Override protected Vec3 getSouthLocation(){return new Vec3(.5,11.25/16d,15.5/16d);}
                @Override protected boolean isSideActive(BlockState state,Direction side){return side.getAxis().isHorizontal();}
            }).between(1,8).requiresWrench().withFormatter(value->(value*2+1)+"×"+(value*2+1));
        range.setValue(RADIUS);behaviours.add(range);
    }
    public int radius(){return range==null?RADIUS:range.getValue();}
    public static boolean supported(FluidStack fluid) {
        return !fluid.isEmpty() && (fluid.getFluid().isSame(Fluids.WATER)
            || fluid.getFluid().isSame(net.neoforged.neoforge.common.NeoForgeMod.MILK.get())
            || fluid.has(DataComponents.POTION_CONTENTS)
            || fluid.getFluid().isSame(dev.ccd.compat.ProcessingMedia.FERTILIZER.source.get()));
    }
    public Direction direction(){return Direction.DOWN;}
    public int reach(){return DEPTH;}
    public int layerRadius(int distance){return radius();}
    public AABB layerBounds(int distance){
        var p=worldPosition.relative(direction(),distance);int r=layerRadius(distance);
        return new AABB(p).inflate(r,0,r);
    }
    public AABB coverageBounds(){
        var p=worldPosition;var d=direction();
        if(d.getAxis().isVertical())return layerBounds(1).minmax(layerBounds(reach()));
        return new AABB(p.relative(d)).minmax(new AABB(p.relative(d,reach())));
    }
    public IFluidHandler handler(Direction side) { return side==direction().getOpposite()?tank:null; }
    private void resetExposure() { runningTicks=0;plantExposure.clear();entityExposure.clear();previous=FluidStack.EMPTY; }
    protected boolean continuousEntityEffects(){return false;}
    private void setSpraying(boolean value) {
        if(spraying==value)return;
        spraying=value;sendData();
    }
    @Override public void tick() {
        super.tick();
        if(level!=null&&level.isClientSide()) {
            if(!(this instanceof AtomizerDiffuserBlockEntity))return;
            if(spraying&&!sprayFluid().isEmpty()&&level.getGameTime()%3==0 && reach()>0) {
                var particle=com.simibubi.create.content.fluids.FluidFX.getFluidParticle(sprayFluid());
                var origin=net.minecraft.world.phys.Vec3.atCenterOf(worldPosition);
                var forward=net.minecraft.world.phys.Vec3.atLowerCornerOf(direction().getNormal());
                for(int i=0;i<2;i++) {
                    var outlet=origin.add(SprinklerBlock.orient(new net.minecraft.world.phys.Vec3(
                        (level.random.nextDouble()-.5)*.6,.13,(level.random.nextDouble()-.5)*.6),direction()));
                    var velocity=forward.scale(.16);
                    level.addParticle(particle,outlet.x,outlet.y,outlet.z,velocity.x,velocity.y,velocity.z);
                }
                for(int i=0;i<10;i++){
                    // Populate every layer, rather than relying on short-lived droplets to reach
                    // the far edge. Their outward motion makes the expanding footprint visible.
                    int distance=1+level.random.nextInt(reach());
                    double spread=layerRadius(distance)+.45;
                    double x=(level.random.nextDouble()*2-1)*spread;
                    double z=(level.random.nextDouble()*2-1)*spread;
                    if(i%3==0) {
                        if(level.random.nextBoolean())x=Math.copySign(spread,x);
                        else z=Math.copySign(spread,z);
                    }
                    var lateral=net.minecraft.world.phys.Vec3.atLowerCornerOf(targetAt(distance,0,0).subtract(worldPosition.relative(direction(),distance)))
                        .add(transverse(x,z));
                    var position=origin.add(forward.scale(distance)).add(lateral);
                    var target=BlockPos.containing(position);
                    if(!covered(target)||level.getBlockState(target).canOcclude())continue;
                    var velocity=forward.scale(.14).add(lateral.scale(.10/distance));
                    level.addParticle(particle,position.x,position.y,position.z,velocity.x,velocity.y,velocity.z);
                }
            }
            return;
        }
        if (!(level instanceof ServerLevel server)) return;
        if(previousDirection!=direction()){resetExposure();previousDirection=direction();invalidateCapabilities();}
        if(fluidSync&&level.getGameTime()%10==0){fluidSync=false;sendData();}
        if (!dev.ccd.CCDFeatures.enabled(getBlockState()) || level.hasNeighborSignal(worldPosition) || !canSpray()) {resetExposure();setSpraying(false);return;}
        setSpraying(true);
        var fluid=sprayFluid();
        if(!previous.isEmpty()&&!FluidStack.isSameFluidSameComponents(previous,fluid))resetExposure();
        previous=fluid.copyWithAmount(1);
        // One mB per tick, exactly 20 mB/s, including when the covered area is empty.
        consumeSpray();
        lastSpray=level.getGameTime();
        runningTicks++;
        if(!(this instanceof AtomizerDiffuserBlockEntity)&&runningTicks%5==0)
            server.sendParticles(net.minecraft.core.particles.ParticleTypes.FALLING_WATER,worldPosition.getX()+.5,
                worldPosition.getY()+.6,worldPosition.getZ()+.5,5,.35,.02,.35,0);
        boolean water=fluid.getFluid().isSame(Fluids.WATER);
        var irrigators=IRRIGATORS.computeIfAbsent(level,ignored->new HashSet<>());
        if(water)irrigators.add(worldPosition);else irrigators.remove(worldPosition);
        boolean fertilizer=fluid.getFluid().isSame(dev.ccd.compat.ProcessingMedia.FERTILIZER.source.get());
        if(runningTicks%20==0 || runningTicks==1) {
            var seenPlants=new HashSet<BlockPos>();
            int width=layerRadius(reach());
            for(int x=-width;x<=width;x++)for(int z=-width;z<=width;z++) {
                for(int distance=1;distance<=reach();distance++) {
                    var pos=targetAt(distance,x,z);
                    if(Math.abs(x)>layerRadius(distance)||Math.abs(z)>layerRadius(distance)||!covered(pos))continue;
                    var state=level.getBlockState(pos);
                    if(water) {
                        if(state.getBlock() instanceof FarmBlock && state.getValue(FarmBlock.MOISTURE)!=7)
                            level.setBlockAndUpdate(pos,state.setValue(FarmBlock.MOISTURE,7));
                        if(state.is(net.minecraft.tags.BlockTags.FIRE))level.removeBlock(pos,false);
                        if(state.getBlock() instanceof CampfireBlock&&state.getValue(CampfireBlock.LIT)) {
                            CampfireBlock.dowse(null,level,pos,state);level.setBlockAndUpdate(pos,state.setValue(CampfireBlock.LIT,false));
                        }
                    }
                    if(fertilizer && (state.getBlock() instanceof CropBlock || state.getBlock() instanceof StemBlock || state.getBlock() instanceof SaplingBlock)
                        && state.getBlock() instanceof BonemealableBlock plant) {
                        seenPlants.add(pos.immutable());
                        int ticks=plantExposure.merge(pos.immutable(),runningTicks==1?1:20,Integer::sum);
                        if(ticks>=100) {
                            plantExposure.put(pos.immutable(),0);
                            var chunkData=FERTILIZED.computeIfAbsent(level,ignored->new HashMap<>());
                            chunkData.entrySet().removeIf(entry->level.getGameTime()-entry.getValue()>=100);
                            long last=chunkData.getOrDefault(pos.immutable(),Long.MIN_VALUE);
                            if((last==Long.MIN_VALUE||level.getGameTime()-last>=100)
                                &&plant.isValidBonemealTarget(level,pos,state)&&plant.isBonemealSuccess(level,level.random,pos,state)) {
                                chunkData.put(pos.immutable(),level.getGameTime());
                                plant.performBonemeal(server,level.random,pos,state);level.levelEvent(1505,pos,0);
                            }
                        }
                    }
                }
            }
            plantExposure.keySet().retainAll(seenPlants);
        }
        var seenEntities=new HashSet<UUID>();
        for(var entity:level.getEntitiesOfClass(LivingEntity.class,coverageBounds())) {
            if(!covered(entity.blockPosition()))continue;
            seenEntities.add(entity.getUUID());
            if(water)entity.clearFire();
            if(!continuousEntityEffects()&&entityExposure.merge(entity.getUUID(),1,Integer::sum)%100!=0)continue;
            if(fluid.getFluid().isSame(net.neoforged.neoforge.common.NeoForgeMod.MILK.get()))entity.removeEffectsCuredBy(net.neoforged.neoforge.common.EffectCures.MILK);
            for(var effect:fluid.getOrDefault(DataComponents.POTION_CONTENTS,PotionContents.EMPTY).getAllEffects()) {
                if(effect.getEffect().value().isInstantenous()) {
                    // Overlapping sprinklers must not multiply an instant effect in the same tick.
                    var data=entity.getPersistentData();
                    String key="CCDSprinklerInstant_"+net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.getKey(effect.getEffect().value());
                    if(data.contains(key)&&data.getLong(key)==level.getGameTime())continue;
                    data.putLong(key,level.getGameTime());
                    effect.getEffect().value().applyInstantenousEffect(null,null,entity,effect.getAmplifier(),1);
                }
                else entity.addEffect(new net.minecraft.world.effect.MobEffectInstance(effect));
            }
        }
        entityExposure.keySet().retainAll(seenEntities);
    }
    public boolean covered(BlockPos target) {
        if(level==null || !coverageBounds().contains(net.minecraft.world.phys.Vec3.atCenterOf(target)))return false;
        var d=direction();
        int distance=Math.abs(target.getX()-worldPosition.getX())*Math.abs(d.getStepX())
            +Math.abs(target.getY()-worldPosition.getY())*Math.abs(d.getStepY())+Math.abs(target.getZ()-worldPosition.getZ())*Math.abs(d.getStepZ());
        if(d.getAxis().isVertical()&&(Math.abs(target.getX()-worldPosition.getX())>layerRadius(distance)
            ||Math.abs(target.getZ()-worldPosition.getZ())>layerRadius(distance)))return false;
        var start=net.minecraft.world.phys.Vec3.atCenterOf(worldPosition);
        var end=net.minecraft.world.phys.Vec3.atCenterOf(target);
        int steps=(int)Math.ceil(start.distanceTo(end)*16);
        var checked=new HashSet<BlockPos>();
        for(int step=1;step<=steps;step++) {
            var pos=BlockPos.containing(start.lerp(end,step/(double)steps));
            if(pos.equals(worldPosition)||pos.equals(target)||!checked.add(pos))continue;
            if(!level.hasChunkAt(pos)||level.getBlockState(pos).canOcclude())return false;
        }
        return true;
    }
    public boolean irrigates(BlockPos target) {
        return level!=null && dev.ccd.CCDFeatures.enabled(getBlockState()) && !level.hasNeighborSignal(worldPosition)
            && !previous.isEmpty() && previous.getFluid().isSame(Fluids.WATER)
            && level.getGameTime()-lastSpray<=1 && covered(target);
    }
    @Override protected void write(CompoundTag tag,HolderLookup.Provider registries,boolean packet) {
        super.write(tag,registries,packet);tag.put("Tank",tank.writeToNBT(registries,new CompoundTag()));
        if(packet)tag.putBoolean("Spraying",spraying);
    }
    @Override protected void read(CompoundTag tag,HolderLookup.Provider registries,boolean packet) {
        super.read(tag,registries,packet);tank.readFromNBT(registries,tag.getCompound("Tank"));resetExposure();
        if(packet)spraying=tag.getBoolean("Spraying");
    }
    @Override public boolean addToGoggleTooltip(List<Component> tooltip,boolean sneaking) {
        dev.ccd.CCDTooltip.containerContents(tooltip,sneaking,tank);
        if(sneaking) {
            dev.ccd.CCDTooltip.stat(tooltip,"ccd.sprinkler.coverage_label",
                Component.translatable("ccd.sprinkler.coverage",radius()*2+1,radius()*2+1,reach()).withStyle(net.minecraft.ChatFormatting.AQUA));
            dev.ccd.CCDTooltip.stat(tooltip,"ccd.sprinkler.consumption_label",
                dev.ccd.CCDTooltip.amount(COST_PER_SECOND).append(Component.translatable("ccd.sprinkler.per_second")));
        }
        return true;
    }
}
