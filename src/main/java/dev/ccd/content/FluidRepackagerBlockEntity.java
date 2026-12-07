package dev.ccd.content;

import com.simibubi.create.content.logistics.packager.repackager.RepackagerBlockEntity;
import dev.ccd.CopperDynamics;
import dev.ccd.logistics.CompositeRepackageHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public final class FluidRepackagerBlockEntity extends RepackagerBlockEntity implements com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation {
    private String problem="ready";
    private final net.neoforged.neoforge.items.IItemHandler externalItems=new dev.ccd.logistics.LiveItemPort(this,()->inventory);
    public net.neoforged.neoforge.items.IItemHandler externalItems(){return externalItems;}
    @Override protected void attemptToRepackage(net.neoforged.neoforge.items.IItemHandler inventory) {
        if(!dev.ccd.CCDFeatures.enabled(getBlockState()) || !dev.ccd.CCDFeatures.enabled("composite_package"))return;
        super.attemptToRepackage(inventory);
        var next=((CompositeRepackageHelper)repackageHelper).problem();
        if(!next.equals(problem)){problem=next;notifyUpdate();}
    }
    public FluidRepackagerBlockEntity(BlockPos pos,BlockState state) {
        super(CopperDynamics.FLUID_REPACKAGER_BE.get(),pos,state);
        repackageHelper=new CompositeRepackageHelper(this);
    }
    @Override public void tick() {
        if (!dev.ccd.CCDFeatures.enabled(getBlockState())) return;
        super.tick();
    }
    @Override public boolean addToGoggleTooltip(java.util.List<net.minecraft.network.chat.Component> tooltip,boolean sneaking){
        boolean shown=false;
        if(problem.equals("ready"))return shown;
        dev.ccd.CCDTooltip.heading(tooltip,"ccd.gui.goggles.packager");
        dev.ccd.CCDTooltip.line(tooltip,net.minecraft.ChatFormatting.YELLOW,"ccd.repackager.problem."+problem);
        return true;
    }
    @Override protected void read(net.minecraft.nbt.CompoundTag tag,net.minecraft.core.HolderLookup.Provider registries,boolean packet){
        super.read(tag,registries,packet);problem=tag.contains("CCDRepackProblem")?tag.getString("CCDRepackProblem"):"ready";
    }
    @Override protected void write(net.minecraft.nbt.CompoundTag tag,net.minecraft.core.HolderLookup.Provider registries,boolean packet){
        super.write(tag,registries,packet);tag.putString("CCDRepackProblem",problem);
    }
}
