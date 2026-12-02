package dev.ccd.content;

import com.simibubi.create.content.processing.burner.BlazeBurnerBlockEntity;
import dev.ccd.CopperDynamics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import com.simibubi.create.foundation.fluid.SmartFluidTank;

/** Native burner with a finite reservoir; all actual fuel acceptance is decided by Create. */
public final class TankBlazeBurnerBlockEntity extends BlazeBurnerBlockEntity implements com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation,dev.ccd.api.OpenFluidPort {
    @Override public net.minecraft.core.Direction openFluidFace(){return net.minecraft.core.Direction.UP;}
    @Override public IFluidHandler openFluidHandler(){return externalTank;}
    public SmartFluidTank tank;
    private boolean storageAvailable(){
        return level!=null&&!isRemoved()&&level.hasChunkAt(worldPosition)
            &&level.getBlockEntity(worldPosition)==this&&dev.ccd.CCDFeatures.enabled(getBlockState());
    }
    private final IFluidHandler externalTank=new IFluidHandler(){
        @Override public int getTanks(){return tank.getTanks();}
        @Override public FluidStack getFluidInTank(int slot){return tank.getFluidInTank(slot).copy();}
        @Override public int getTankCapacity(int slot){return tank.getTankCapacity(slot);}
        @Override public boolean isFluidValid(int slot,FluidStack fluid){return storageAvailable()&&tank.isFluidValid(slot,fluid);}
        @Override public int fill(FluidStack fluid,FluidAction action){return storageAvailable()?tank.fill(fluid,action):0;}
        @Override public FluidStack drain(int amount,FluidAction action){return storageAvailable()?tank.drain(amount,action):FluidStack.EMPTY;}
        @Override public FluidStack drain(FluidStack fluid,FluidAction action){return storageAvailable()?tank.drain(fluid,action):FluidStack.EMPTY;}
    };
    private boolean acceptsFuel(FluidStack fluid){
            // Buffer native liquid fuels even while the burner cannot currently take more fuel.
            if(fluid.isEmpty()||!dev.ccd.CCDFeatures.enabled(fluid.getFluid()))return false;
            var bucket=new ItemStack(fluid.getFluid().getBucket());
            if(dev.ccd.compat.TankLiquidFuels.find(fluid)!=null)return true;
            if(dev.ccd.compat.LiquidFuelCompat.find(fluid.getFluid())!=null)return true;
            if(dev.ccd.compat.AdditionLiquidFuelCompat.find(level,fluid)!=null)return true;
            return !bucket.isEmpty()
                && (fluid.getFluid().isSame(net.minecraft.world.level.material.Fluids.LAVA)
                || fluid.getFluid().isSame(dev.ccd.compat.ProcessingMedia.ALL.getFirst().source.get())
                || bucket.getBurnTime(net.minecraft.world.item.crafting.RecipeType.SMELTING)>0
                || tryUpdateFuel(bucket,false,true));
    }
    public TankBlazeBurnerBlockEntity(BlockPos pos,BlockState state){super(CopperDynamics.TANK_BURNER_BE.get(),pos,state);}
    @Override public void addBehaviours(java.util.List<com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour> behaviours){
        super.addBehaviours(behaviours);
        var storage=com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour.single(this,4000);
        behaviours.add(storage);tank=storage.getPrimaryHandler();tank.setValidator(this::acceptsFuel);
    }
    @Override public void tick(){
        if (!dev.ccd.CCDFeatures.enabled(getBlockState())) return;
        super.tick();
        // Native creative fuel owns the selected heat level and never consumes fuel.
        if (isCreative()) return;
        // Saved disabled media remain recoverable, but no fuel adapter may burn them.
        if(!tank.isEmpty()&&!dev.ccd.CCDFeatures.enabled(tank.getFluid().getFluid()))return;
        if(level!=null&&!level.isClientSide()&&!tank.isEmpty()){
            var fuel=dev.ccd.compat.TankLiquidFuels.find(tank.getFluid());
            if(fuel==null)fuel=dev.ccd.compat.LiquidFuelCompat.find(tank.getFluid().getFluid());
            if(fuel==null)fuel=dev.ccd.compat.AdditionLiquidFuelCompat.find(level,tank.getFluid());
            if(fuel!=null){
                // A queued ordinary liquid must not downgrade still-burning special fuel.
                if(activeFuel==FuelType.SPECIAL&&!fuel.superheated())return;
                int retained=fuel.superheated()&&activeFuel!=FuelType.SPECIAL?0:remainingBurnTime;
                if(fuel.amount()>0&&fuel.ticks()>0&&tank.getFluidAmount()>=fuel.amount()&&retained<=MAX_HEAT_CAPACITY-fuel.ticks()){
                    activeFuel=fuel.superheated()?FuelType.SPECIAL:FuelType.NORMAL;
                    remainingBurnTime=retained+fuel.ticks();
                    tank.drain(fuel.amount(),IFluidHandler.FluidAction.EXECUTE);
                    updateBlockState();
                }
                return;
            }
        }
        if(level==null||level.isClientSide()||level.getGameTime()%10!=0||tank.getFluidAmount()<1000)return;
        var fluid=tank.getFluid();
        var bucket=new ItemStack(fluid.getFluid().getBucket());
        if(!bucket.isEmpty()&&tryUpdateFuel(bucket,false,true)&&tryUpdateFuel(bucket,false,false))
            tank.drain(1000,IFluidHandler.FluidAction.EXECUTE);
    }
    @Override public boolean addToGoggleTooltip(java.util.List<net.minecraft.network.chat.Component> tooltip,boolean sneaking){
        dev.ccd.CCDTooltip.fluidContents(tooltip,tank.isEmpty()?java.util.List.of():java.util.List.of(tank.getFluid()),tank.getCapacity());
        dev.ccd.CCDTooltip.heading(tooltip,"ccd.tank_burner.heating");
        dev.ccd.CCDTooltip.line(tooltip,net.minecraft.ChatFormatting.AQUA,"ccd.tank_burner.heat."+getHeatLevelFromBlock().getSerializedName());
        if(!isCreative()&&remainingBurnTime>0)dev.ccd.CCDTooltip.stat(tooltip,"ccd.tank_burner.remaining_label",dev.ccd.CCDTooltip.number((remainingBurnTime+19)/20)
            .append(net.minecraft.network.chat.Component.translatable("ccd.unit.seconds")));
        return true;
    }
}
