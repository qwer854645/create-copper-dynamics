package dev.ccd.content;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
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

/** Continuous area application: fluid costs depend on running time, never on target count. */
public abstract class SprinklerBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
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
    private boolean spraying;
    private final Map<BlockPos,Integer> plantExposure=new HashMap<>();
    private final Map<BlockPos,Integer> ruleExposure=new HashMap<>();
    private FluidStack previous=FluidStack.EMPTY;
    private int runningTicks;
    private long lastSpray=Long.MIN_VALUE;
    private Direction previousDirection;
    protected SprinklerBlockEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type,BlockPos pos,BlockState state){super(type,pos,state);}
    protected abstract FluidStack sprayFluid();
    protected abstract boolean canSpray();
    public abstract BlockPos targetAt(int distance,int x,int z);
    protected abstract Vec3 transverse(double x,double z);
    @Override public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}
    public static boolean supported(FluidStack fluid) {
        return !fluid.isEmpty() && (fluid.getFluid().isSame(Fluids.WATER)
            || dev.ccd.CCDFluids.isPowderSnow(fluid.getFluid())
            || fluid.getFluid().isSame(net.neoforged.neoforge.common.NeoForgeMod.MILK.get())
            || fluid.has(DataComponents.POTION_CONTENTS)
            || fluid.getFluid().isSame(dev.ccd.compat.ProcessingMedia.FERTILIZER.source.get()));
    }
    public abstract Direction direction();
    public abstract int reach();
    public abstract int layerRadius(int distance);
    public abstract AABB layerBounds(int distance);
    public abstract AABB coverageBounds();
    private void resetExposure() { runningTicks=0;plantExposure.clear();ruleExposure.clear();previous=FluidStack.EMPTY; }
    private void setSpraying(boolean value) {
        if(spraying==value)return;
        spraying=value;sendData();
    }
    @Override public void tick() {
        super.tick();
        if(level!=null&&level.isClientSide()) {
            if(spraying&&!sprayFluid().isEmpty())dev.ccd.client.IrrigationSound.tick(level,
                dev.ccd.compat.SableIrrigation.toWorld(dev.ccd.compat.SableIrrigation.space(level,worldPosition),Vec3.atCenterOf(worldPosition)));
            if(spraying&&!sprayFluid().isEmpty()&&level.getGameTime()%3==0 && reach()>0) {
                var particle=com.simibubi.create.content.fluids.FluidFX.getFluidParticle(sprayFluid());
                var space=dev.ccd.compat.SableIrrigation.space(level,worldPosition);
                var origin=net.minecraft.world.phys.Vec3.atCenterOf(worldPosition);
                var forward=net.minecraft.world.phys.Vec3.atLowerCornerOf(direction().getNormal());
                // Keep a visible central jet without letting outlet particles dominate the volume.
                for(int i=0;i<1;i++) {
                    var outlet=origin.add(SprinklerBlock.orient(new net.minecraft.world.phys.Vec3(
                        (level.random.nextDouble()-.5)*.6,.13,(level.random.nextDouble()-.5)*.6),direction()));
                    var velocity=forward.scale(.16);
                    velocity=dev.ccd.compat.SableIrrigation.toWorld(space,outlet.add(velocity)).subtract(dev.ccd.compat.SableIrrigation.toWorld(space,outlet));
                    outlet=dev.ccd.compat.SableIrrigation.toWorld(space,outlet);
                    level.addParticle(particle,outlet.x,outlet.y,outlet.z,velocity.x,velocity.y,velocity.z);
                }
                for(int i=0;i<14;i++){
                    // Populate every layer, rather than relying on short-lived droplets to reach
                    // the far edge. Their outward motion makes the expanding footprint visible.
                    int distance=1+level.random.nextInt(reach());
                    double spread=layerRadius(distance)+.45;
                    double x=(level.random.nextDouble()*2-1)*spread;
                    double z=(level.random.nextDouble()*2-1)*spread;
                    if(i%5==0) {
                        if(level.random.nextBoolean())x=Math.copySign(spread,x);
                        else z=Math.copySign(spread,z);
                    }
                    var lateral=net.minecraft.world.phys.Vec3.atLowerCornerOf(targetAt(distance,0,0).subtract(worldPosition.relative(direction(),distance)))
                        .add(transverse(x,z));
                    var position=origin.add(forward.scale(distance)).add(lateral);
                    var target=BlockPos.containing(position);
                    if(!covered(target)||level.getBlockState(target).canOcclude())continue;
                    var velocity=forward.scale(.14).add(lateral.scale(.10/distance));
                    velocity=dev.ccd.compat.SableIrrigation.toWorld(space,position.add(velocity)).subtract(dev.ccd.compat.SableIrrigation.toWorld(space,position));
                    position=dev.ccd.compat.SableIrrigation.toWorld(space,position);
                    level.addParticle(particle,position.x,position.y,position.z,velocity.x,velocity.y,velocity.z);
                }
            }
            return;
        }
        if (!(level instanceof ServerLevel server)) return;
        if(previousDirection!=direction()){resetExposure();previousDirection=direction();invalidateCapabilities();}
        if (!dev.ccd.CCDFeatures.enabled(getBlockState()) || level.hasNeighborSignal(worldPosition) || !canSpray()) {resetExposure();setSpraying(false);return;}
        setSpraying(true);
        var fluid=sprayFluid();
        if(!previous.isEmpty()&&!FluidStack.isSameFluidSameComponents(previous,fluid))resetExposure();
        previous=fluid.copyWithAmount(1);
        lastSpray=level.getGameTime();
        runningTicks++;
        boolean water=fluid.getFluid().isSame(Fluids.WATER);
        var irrigators=IRRIGATORS.computeIfAbsent(level,ignored->new HashSet<>());
        if(water)irrigators.add(worldPosition);else irrigators.remove(worldPosition);
        boolean fertilizer=fluid.getFluid().isSame(dev.ccd.compat.ProcessingMedia.FERTILIZER.source.get());
        if(runningTicks%20==0 || runningTicks==1) {
            var rules=dev.ccd.atomizing.IrrigationRules.matching(server,fluid);
            var seenPlants=new HashSet<BlockPos>();
            var seenRuleTargets=new HashSet<BlockPos>();
            var targets=new HashSet<BlockPos>();
            var space=dev.ccd.compat.SableIrrigation.space(level,worldPosition);
            int width=layerRadius(reach());
            for(int x=-width;x<=width;x++)for(int z=-width;z<=width;z++) {
                for(int distance=1;distance<=reach();distance++) {
                    var local=targetAt(distance,x,z);
                    if(Math.abs(x)>layerRadius(distance)||Math.abs(z)>layerRadius(distance))continue;
                    targets.addAll(dev.ccd.compat.SableIrrigation.blocksAt(level,
                        dev.ccd.compat.SableIrrigation.toWorld(space,Vec3.atCenterOf(local)),space));
                }
            }
            for(var pos:targets){
                    if(!level.hasChunkAt(pos)||!coversBlock(pos))continue;
                    var state=level.getBlockState(pos);
                    if(!rules.isEmpty()) {
                        seenRuleTargets.add(pos.immutable());
                        dev.ccd.atomizing.IrrigationRules.apply(server,pos,
                            ruleExposure.merge(pos.immutable(),runningTicks==1?1:20,Integer::sum),rules);
                    }
                    if(water) {
                        if(state.getBlock() instanceof FarmBlock && state.getValue(FarmBlock.MOISTURE)!=7)
                            level.setBlockAndUpdate(pos,state.setValue(FarmBlock.MOISTURE,7));
                        if(state.is(net.minecraft.tags.BlockTags.FIRE))level.removeBlock(pos,false);
                        if(state.getBlock() instanceof CampfireBlock&&state.getValue(CampfireBlock.LIT)) {
                            CampfireBlock.dowse(null,level,pos,state);level.setBlockAndUpdate(pos,state.setValue(CampfireBlock.LIT,false));
                        }
                    }
                    if(fertilizer && FertilizerApplication.allowed(state)) {
                        seenPlants.add(pos.immutable());
                        int ticks=plantExposure.merge(pos.immutable(),runningTicks==1?1:20,Integer::sum);
                        if(ticks>=100) {
                            plantExposure.put(pos.immutable(),0);
                            var chunkData=FERTILIZED.computeIfAbsent(level,ignored->new HashMap<>());
                            chunkData.entrySet().removeIf(entry->level.getGameTime()-entry.getValue()>=100);
                            long last=chunkData.getOrDefault(pos.immutable(),Long.MIN_VALUE);
                            if((last==Long.MIN_VALUE||level.getGameTime()-last>=100)
                                &&FertilizerApplication.apply(server,pos)) {
                                chunkData.put(pos.immutable(),level.getGameTime());
                            }
                        }
                    }
            }
            plantExposure.keySet().retainAll(seenPlants);
            ruleExposure.keySet().retainAll(seenRuleTargets);
        }
        var space=dev.ccd.compat.SableIrrigation.space(level,worldPosition);
        for(var entity:level.getEntitiesOfClass(LivingEntity.class,dev.ccd.compat.SableIrrigation.toWorld(space,coverageBounds()))) {
            var local=dev.ccd.compat.SableIrrigation.toLocal(space,entity.position());
            if(!covered(BlockPos.containing(local)))continue;
            if(this instanceof AtomizerDiffuserBlockEntity irrigator&&irrigator.source()!=null)
                irrigator.source().applyIrrigatorContact(entity,fluid);
            if(water)IrrigationWaterEffects.apply(entity);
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
    public abstract boolean covered(BlockPos target);
    public boolean coversBlock(BlockPos target){
        var space=dev.ccd.compat.SableIrrigation.space(level,worldPosition);
        return covered(BlockPos.containing(dev.ccd.compat.SableIrrigation.blockInSource(level,target,space)));
    }
    public boolean irrigates(BlockPos target) {
        return level!=null && dev.ccd.CCDFeatures.enabled(getBlockState()) && !level.hasNeighborSignal(worldPosition)
            && !previous.isEmpty() && previous.getFluid().isSame(Fluids.WATER)
            && level.getGameTime()-lastSpray<=1 && coversBlock(target);
    }
    @Override protected void write(CompoundTag tag,HolderLookup.Provider registries,boolean packet) {
        super.write(tag,registries,packet);
        if(packet)tag.putBoolean("Spraying",spraying);
    }
    @Override protected void read(CompoundTag tag,HolderLookup.Provider registries,boolean packet) {
        super.read(tag,registries,packet);resetExposure();
        if(packet)spraying=tag.getBoolean("Spraying");
    }
    @Override public boolean addToGoggleTooltip(List<Component> tooltip,boolean sneaking) {
        return false;
    }
}
