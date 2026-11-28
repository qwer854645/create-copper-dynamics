package dev.ccd.mixin;

import java.util.*;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.ccd.content.SmartFluidTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Sable moves a whole batch before connectivity ticks. Preserve controller-owned
 * cargo across its temporary disconnected states, then let native tanks reform. */
@Pseudo
@Mixin(targets="dev.ryanhcode.sable.api.SubLevelAssemblyHelper",remap=false)
abstract class SableTankMovementMixin {
    @WrapMethod(method="moveBlocks")
    private static void ccd$moveTanks(ServerLevel level,@Coerce Object transform,Iterable<BlockPos> positions,Operation<Void> original){
        var parts=new ArrayList<BlockPos>();positions.forEach(p->parts.add(p.immutable()));
        var groups=new HashMap<BlockPos,List<BlockPos>>();
        var cargo=new HashMap<BlockPos,List<FluidStack>>();
        var bridgeFilters=new HashMap<BlockPos,Map<net.minecraft.core.Direction,net.minecraft.nbt.CompoundTag>>();
        for(var pos:parts)if(level.getBlockEntity(pos) instanceof dev.ccd.content.FluidAccessBlockEntity access&&access.filters!=null){
            var saved=new EnumMap<net.minecraft.core.Direction,net.minecraft.nbt.CompoundTag>(net.minecraft.core.Direction.class);
            for(var side:net.minecraft.core.Direction.values()){
                var filter=access.filters.get(side);if(filter==null)continue;
                var tag=new net.minecraft.nbt.CompoundTag();filter.write(tag,level.registryAccess(),false);saved.put(side,tag);
            }
            bridgeFilters.put(pos,saved);
        }
        for(var pos:parts)if(level.getBlockEntity(pos) instanceof SmartFluidTankBlockEntity tank){
            var root=tank.getControllerBE();
            if(root==null||groups.containsKey(root.getBlockPos()))continue;
            var members=new ArrayList<BlockPos>();
            for(int y=0;y<root.getHeight();y++)for(int x=0;x<root.getWidth();x++)for(int z=0;z<root.getWidth();z++){
                var member=root.getBlockPos().offset(root.structureOffset(x,y,z));
                if(level.hasChunkAt(member)&&level.getBlockEntity(member) instanceof SmartFluidTankBlockEntity actual&&actual.getController().equals(root.getBlockPos()))members.add(member);
            }
            var view=root.inventory.snapshot();
            if(view!=null){groups.put(root.getBlockPos(),members);cargo.put(root.getBlockPos(),view.fluids());}
        }
        original.call(level,transform,parts);
        try{
            var targetLevel=(ServerLevel)transform.getClass().getMethod("getLevel").invoke(transform);
            var apply=transform.getClass().getMethod("apply",BlockPos.class);
            var rotation=(net.minecraft.world.level.block.Rotation)transform.getClass().getMethod("getRotation").invoke(transform);
            for(var entry:bridgeFilters.entrySet())if(targetLevel.getBlockEntity((BlockPos)apply.invoke(transform,entry.getKey())) instanceof dev.ccd.content.FluidAccessBlockEntity access&&access.filters!=null){
                for(var filter:entry.getValue().entrySet()){
                    var targetFilter=access.filters.get(rotation.rotate(filter.getKey()));
                    if(targetFilter!=null)targetFilter.read(filter.getValue(),targetLevel.registryAccess(),false);
                }
                access.notifyUpdate();targetLevel.invalidateCapabilities(access.getBlockPos());
            }
            if(rotation!=net.minecraft.world.level.block.Rotation.NONE)for(var pos:parts){
                if(targetLevel.getBlockEntity((BlockPos)apply.invoke(transform,pos)) instanceof dev.ccd.content.FluidArmBlockEntity arm)
                    arm.transform(arm,new com.simibubi.create.content.contraptions.StructureTransform(BlockPos.ZERO,net.minecraft.core.Direction.Axis.Y,rotation,net.minecraft.world.level.block.Mirror.NONE));
            }
            for(var entry:cargo.entrySet()){
                var fluids=new ArrayList<FluidStack>();entry.getValue().forEach(f->fluids.add(f.copy()));int index=0;
                for(var pos:groups.get(entry.getKey())){
                    boolean moved=parts.contains(pos);
                    var target=moved?(BlockPos)apply.invoke(transform,pos):pos;
                    var destinationLevel=moved?targetLevel:level;
                    if(!(destinationLevel.getBlockEntity(target) instanceof SmartFluidTankBlockEntity member))continue;
                    int room=com.simibubi.create.content.fluids.tank.FluidTankBlockEntity.getCapacityMultiplier();
                    var contents=new ArrayList<FluidStack>();
                    while(room>0&&index<fluids.size()){
                        var fluid=fluids.get(index);int amount=Math.min(room,fluid.getAmount());contents.add(fluid.copyWithAmount(amount));fluid.shrink(amount);room-=amount;if(fluid.isEmpty())index++;
                    }
                    member.restoreMovedMember(contents);
                }
            }
            // Capability queries during batch notifications can observe an incomplete
            // vault and cache null. Notify again once all shell parts are present.
            for(var pos:parts){
                var target=(BlockPos)apply.invoke(transform,pos);
                var state=targetLevel.getBlockState(target);
                if(state.getBlock() instanceof dev.ccd.content.CopperWaterSupplyBlock supply)
                    supply.neighborChanged(state,targetLevel,target,supply,target,false);
                if(targetLevel.getBlockState(target).getBlock() instanceof dev.ccd.content.FluidSourceVaultBlock)
                    targetLevel.invalidateCapabilities(target);
            }
        }catch(ReflectiveOperationException error){throw new IllegalStateException("Sable tank relocation",error);}
    }
}
