package dev.ccd.mixin;

import java.util.*;
import com.simibubi.create.content.contraptions.*;
import dev.ccd.content.SmartFluidTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Native sideways placement dissolves old tank shapes. Distribute mounted cargo
 * among actual members before their first connectivity tick, rather than clipping
 * the whole payload to the old controller's temporary single-block capacity. */
@Mixin(Contraption.class)
abstract class SmartTankContraptionPlacementMixin {
    @Unique private Map<BlockPos,List<BlockPos>> ccd$groups;
    @Inject(method="addBlocksToWorld",at=@At("HEAD"))
    private void ccd$captureGroups(Level level,StructureTransform transform,CallbackInfo ci){
        ccd$groups=null;
        // The native method returns immediately after its first disassembly.
        // Its RETURN injections still run, so never replay the mounted snapshot.
        if(((Contraption)(Object)this).disassembled)return;
        ccd$groups=new HashMap<>();
        if(transform.rotationAxis==null||transform.rotationAxis==net.minecraft.core.Direction.Axis.Y||transform.rotation==net.minecraft.world.level.block.Rotation.NONE)return;
        for(var info:((Contraption)(Object)this).getBlocks().values()){
            if(!(info.state().getBlock() instanceof dev.ccd.content.SmartFluidTankBlock))continue;
            var tag=info.nbt();var root=tag!=null&&tag.contains("Controller")?net.createmod.catnip.nbt.NBTHelper.readBlockPos(tag,"Controller"):info.pos();
            ccd$groups.computeIfAbsent(root,k->new ArrayList<>()).add(info.pos());
        }
    }
    @Inject(method="addBlocksToWorld",at=@At("RETURN"))
    private void ccd$restoreGroups(Level level,StructureTransform transform,CallbackInfo ci){
        if(ccd$groups==null)return;
        var storages=((Contraption)(Object)this).getStorage().getFluids().storages;
        for(var group:ccd$groups.entrySet()){
            var storage=storages.get(group.getKey());if(!(storage instanceof dev.ccd.logistics.SmartTankMountedStorage))continue;
            var cargo=new ArrayList<FluidStack>();for(int i=0;i<storage.getTanks();i++){var fluid=storage.getFluidInTank(i);if(!fluid.isEmpty())cargo.add(fluid.copy());}
            int index=0;
            for(var local:group.getValue()){
                if(!(level.getBlockEntity(transform.apply(local)) instanceof SmartFluidTankBlockEntity member))continue;
                int room=com.simibubi.create.content.fluids.tank.FluidTankBlockEntity.getCapacityMultiplier();
                var contents=new ArrayList<FluidStack>();
                while(room>0&&index<cargo.size()){
                    var fluid=cargo.get(index);int take=Math.min(room,fluid.getAmount());contents.add(fluid.copyWithAmount(take));fluid.shrink(take);room-=take;if(fluid.isEmpty())index++;
                }
                member.restoreMovedMember(contents);
            }
        }
        ccd$groups=null;
    }
}
