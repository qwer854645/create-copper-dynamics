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
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Continuous area application: fluid costs depend on running time, never on target count. */
public final class SprinklerBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
    private static final Map<net.minecraft.world.level.Level,Map<BlockPos,Long>> FERTILIZED=new WeakHashMap<>();
    public static final int CAPACITY=1000, RADIUS=1, DEPTH=8, COST_PER_SECOND=20;
    private boolean fluidSync;
    private boolean spraying;
    public final SmartFluidTank tank=new SmartFluidTank(CAPACITY, fluid->{setChanged();fluidSync=true;}) {
        @Override public boolean isFluidValid(FluidStack fluid) { return supported(fluid); }
    };
    private final Map<BlockPos,Integer> plantExposure=new HashMap<>();
    private FluidStack previous=FluidStack.EMPTY;
    private int runningTicks;
    private long lastSpray=Long.MIN_VALUE;
    public SprinklerBlockEntity(BlockPos pos, BlockState state) { super(CopperDynamics.SPRINKLER_BE.get(),pos,state); }
    @Override public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}
    public int radius(){return RADIUS;}
    public static boolean supported(FluidStack fluid) {
        return !fluid.isEmpty() && (fluid.getFluid().isSame(Fluids.WATER)
            || fluid.getFluid().isSame(net.neoforged.neoforge.common.NeoForgeMod.MILK.get())
            || fluid.has(DataComponents.POTION_CONTENTS)
            || fluid.getFluid().isSame(dev.ccd.compat.ProcessingMedia.FERTILIZER.source.get()));
    }
    public IFluidHandler handler(Direction side) { return side==Direction.UP?tank:null; }
    private void resetExposure() { runningTicks=0;plantExposure.clear();previous=FluidStack.EMPTY; }
    private void setSpraying(boolean value) {
        if(spraying==value)return;
        spraying=value;sendData();
    }
    @Override public void tick() {
        super.tick();
        if(level!=null&&level.isClientSide()) {
            if(spraying&&!tank.isEmpty()&&level.getGameTime()%5==0) {
                var particle=com.simibubi.create.content.fluids.FluidFX.getFluidParticle(tank.getFluid());
                for(int i=0;i<5;i++)level.addParticle(particle,
                    worldPosition.getX()+.5+(level.random.nextDouble()-.5)*.7,
                    worldPosition.getY()+.63,
                    worldPosition.getZ()+.5+(level.random.nextDouble()-.5)*.7,
                    (level.random.nextDouble()-.5)*.04,-.12,(level.random.nextDouble()-.5)*.04);
            }
            return;
        }
        if (!(level instanceof ServerLevel server)) return;
        if(fluidSync&&level.getGameTime()%10==0){fluidSync=false;sendData();}
        if (!dev.ccd.CCDFeatures.enabled(getBlockState()) || level.hasNeighborSignal(worldPosition) || tank.isEmpty()) {resetExposure();setSpraying(false);return;}
        setSpraying(true);
        var fluid=tank.getFluid().copy();
        if(!previous.isEmpty()&&!FluidStack.isSameFluidSameComponents(previous,fluid))resetExposure();
        previous=fluid.copyWithAmount(1);
        // One mB per tick, exactly 20 mB/s, including when the covered area is empty.
        tank.drain(1,IFluidHandler.FluidAction.EXECUTE);
        lastSpray=level.getGameTime();
        runningTicks++;
        boolean water=fluid.getFluid().isSame(Fluids.WATER);
        boolean fertilizer=fluid.getFluid().isSame(dev.ccd.compat.ProcessingMedia.FERTILIZER.source.get());
        if(runningTicks%20==0 || runningTicks==1) {
            var seenPlants=new HashSet<BlockPos>();
            for(int x=-radius();x<=radius();x++)for(int z=-radius();z<=radius();z++) {
                for(int y=1;y<=DEPTH;y++) {
                    var pos=worldPosition.offset(x,-y,z);
                    if(!level.hasChunkAt(pos))break;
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
                    if(state.canOcclude())break;
                }
            }
            plantExposure.keySet().retainAll(seenPlants);
        }
        for(var entity:level.getEntitiesOfClass(LivingEntity.class,new AABB(worldPosition).inflate(radius(),0,radius()).expandTowards(0,-DEPTH,0))) {
            if(!covered(entity.blockPosition()))continue;
            if(water)entity.clearFire();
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
    }
    public boolean covered(BlockPos target) {
        if(level==null || Math.abs(target.getX()-worldPosition.getX())>radius() || Math.abs(target.getZ()-worldPosition.getZ())>radius()
            || target.getY()>=worldPosition.getY() || target.getY()<worldPosition.getY()-DEPTH)return false;
        for(int y=worldPosition.getY()-1;y>target.getY();y--) {
            var pos=new BlockPos(target.getX(),y,target.getZ());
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
                Component.translatable("ccd.sprinkler.coverage",radius()*2+1,radius()*2+1,DEPTH).withStyle(net.minecraft.ChatFormatting.AQUA));
            dev.ccd.CCDTooltip.stat(tooltip,"ccd.sprinkler.consumption_label",
                dev.ccd.CCDTooltip.amount(COST_PER_SECOND).append(Component.translatable("ccd.sprinkler.per_second")));
        }
        return true;
    }
}
