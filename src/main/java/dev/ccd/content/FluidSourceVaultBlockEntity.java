package dev.ccd.content;

import dev.ccd.CopperDynamics;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.*;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.minecraft.world.item.ItemStack;

public final class FluidSourceVaultBlockEntity extends BlockEntity implements com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation {
    public boolean dismantling,creativeRemoval;
    private boolean infinite;
    public static int threshold(){long blocks=com.simibubi.create.infrastructure.config.AllConfigs.server().fluids.hosePulleyBlockThreshold.get();return (int)Math.clamp(Math.max(1,blocks)*1000L,1000,Integer.MAX_VALUE);}
    public static boolean eligible(net.minecraft.world.level.material.Fluid fluid){var config=com.simibubi.create.infrastructure.config.AllConfigs.server().fluids;return config.hosePulleyBlockThreshold.get()!=-1&&config.bottomlessFluidMode.get().test(fluid);}
    private boolean available(){return level!=null&&dev.ccd.CCDFeatures.enabled(getBlockState())&&FluidSourceVaultBlock.controller(level,worldPosition)==this;}
    public final FluidTank tank=new FluidTank(Integer.MAX_VALUE){
        @Override public int getCapacity(){return infinite?Math.max(threshold(),getFluidAmount()):threshold();}
        @Override public int fill(FluidStack resource,FluidAction action){if(!available()||infinite)return 0;int accepted=Math.min(resource.getAmount(),Math.max(0,getCapacity()-getFluidAmount()));if(accepted==0)return 0;return super.fill(resource.copyWithAmount(accepted),action);}
        @Override public FluidStack drain(int amount,FluidAction action){if(!available()||amount<=0)return FluidStack.EMPTY;if(infinite)return eligible(getFluid().getFluid())?getFluid().copyWithAmount(amount):FluidStack.EMPTY;return super.drain(amount,action);}
        @Override public FluidStack drain(FluidStack resource,FluidAction action){return FluidStack.isSameFluidSameComponents(resource,getFluid())?drain(resource.getAmount(),action):FluidStack.EMPTY;}
        @Override protected void onContentsChanged(){if(!infinite&&getFluidAmount()>=threshold()&&eligible(getFluid().getFluid()))infinite=true;setChanged();if(level!=null)level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);}
    };
    public FluidSourceVaultBlockEntity(BlockPos pos,BlockState state){super(CopperDynamics.FLUID_SOURCE_VAULT_BE.get(),pos,state);}
    public ItemStack portable(){var stack=new ItemStack(CopperDynamics.FLUID_SOURCE_VAULT_ITEM.get());var tag=new CompoundTag();tag.put("Tank",tank.writeToNBT(level.registryAccess(),new CompoundTag()));tag.putBoolean("Infinite",infinite);tag.putInt("Amount",tank.getFluidAmount());stack.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(tag));return stack;}
    public void restore(CompoundTag tag){if(tag.contains("Tank"))tank.readFromNBT(level.registryAccess(),tag.getCompound("Tank"));infinite=tag.getBoolean("Infinite")&&!tank.isEmpty();setChanged();level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);}
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries){return saveWithoutMetadata(registries);}
    @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket(){return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);}
    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider registries){super.saveAdditional(tag,registries);tag.put("Tank",tank.writeToNBT(registries,new CompoundTag()));tag.putBoolean("Infinite",infinite);}
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registries){super.loadAdditional(tag,registries);tank.readFromNBT(registries,tag.getCompound("Tank"));infinite=tag.getBoolean("Infinite")&&!tank.isEmpty();}
    @Override public boolean addToGoggleTooltip(java.util.List<net.minecraft.network.chat.Component> lines,boolean sneaking){
        dev.ccd.CCDTooltip.heading(lines,"ccd.gui.goggles.source_vault");
        boolean allowed=!tank.isEmpty()&&eligible(tank.getFluid().getFluid());
        String status=infinite?allowed?"ccd.source_vault.infinite":"ccd.source_vault.disabled":tank.isEmpty()?"ccd.source_vault.empty":allowed?"ccd.source_vault.filling":"ccd.source_vault.finite_only";
        dev.ccd.CCDTooltip.line(lines,infinite&&allowed?net.minecraft.ChatFormatting.AQUA:!tank.isEmpty()&&!allowed?net.minecraft.ChatFormatting.YELLOW:net.minecraft.ChatFormatting.GRAY,status);
        if(!tank.isEmpty())dev.ccd.CCDTooltip.stat(lines,"ccd.source_vault.fluid",dev.ccd.compat.FluidNames.name(tank.getFluid()).copy().withStyle(net.minecraft.ChatFormatting.AQUA));
        if(!infinite){
            dev.ccd.CCDTooltip.stat(lines,"ccd.source_vault.fill_label",dev.ccd.CCDTooltip.amount(tank.getFluidAmount()).append(" / ").append(dev.ccd.CCDTooltip.amount(threshold())));
            dev.ccd.CCDTooltip.stat(lines,"ccd.source_vault.percent_label",dev.ccd.CCDTooltip.number(Math.min(100,100d*tank.getFluidAmount()/threshold())).append("%"));
        }
        return true;
    }
}
