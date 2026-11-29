package dev.ccd.content;

import com.simibubi.create.content.logistics.packager.repackager.RepackagerBlockEntity;
import dev.ccd.CopperDynamics;
import dev.ccd.logistics.CompositeRepackageHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public final class FluidRepackagerBlockEntity extends RepackagerBlockEntity {
    private final net.neoforged.neoforge.items.IItemHandler externalItems=new dev.ccd.logistics.LiveItemPort(this,()->inventory);
    public net.neoforged.neoforge.items.IItemHandler externalItems(){return externalItems;}
    @Override protected void attemptToRepackage(net.neoforged.neoforge.items.IItemHandler inventory) {
        if(!dev.ccd.CCDFeatures.enabled(getBlockState()) || !dev.ccd.CCDFeatures.enabled("composite_package"))return;
        var plan=dev.ccd.logistics.DirectFluidPacking.plan(inventory);
        if(plan!=null){
            if(dev.ccd.logistics.DirectFluidPacking.execute(inventory,plan,stack->
                net.minecraft.world.Containers.dropItemStack(level,worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5,stack))){
                heldBox=plan.output();updateSignAddress();
                if(!signBasedAddress.isBlank())com.simibubi.create.content.logistics.box.PackageItem.addAddress(heldBox,signBasedAddress);
                animationInward=false;animationTicks=CYCLE;notifyUpdate();
            }
            return;
        }
        super.attemptToRepackage(inventory);
    }
    public FluidRepackagerBlockEntity(BlockPos pos,BlockState state) {
        super(CopperDynamics.FLUID_REPACKAGER_BE.get(),pos,state);
        repackageHelper=new CompositeRepackageHelper(this);
    }
    @Override public void tick() {
        if (!dev.ccd.CCDFeatures.enabled(getBlockState())) return;
        super.tick();
    }
}
