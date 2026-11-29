package dev.ccd.logistics;

import java.util.List;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.api.contraption.storage.fluid.*;
import dev.ccd.content.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

/** One shared multi-fluid inventory per captured controller. */
public final class SmartTankMountedStorage extends WrapperMountedFluidStorage<SmartTankInventory> implements com.simibubi.create.api.contraption.storage.SyncedMountedStorage {
    public static final com.mojang.serialization.MapCodec<SmartTankMountedStorage> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
        Codec.intRange(1,Integer.MAX_VALUE).fieldOf("capacity").forGetter(s->s.capacity),
        Codec.intRange(1,64).fieldOf("types").forGetter(s->s.types),
        FluidStack.CODEC.listOf().fieldOf("fluids").forGetter(SmartTankMountedStorage::contents),
        Codec.STRING.fieldOf("feature").forGetter(s->s.feature)
    ).apply(i,SmartTankMountedStorage::new));
    private final int capacity,types;
    private final String feature;
    private boolean dirty;
    public SmartTankMountedStorage(int capacity,int types,List<FluidStack> fluids){
        this(capacity,types,fluids,"smart_fluid_tank");
    }
    public SmartTankMountedStorage(int capacity,int types,List<FluidStack> fluids,String feature){
        super(dev.ccd.CopperDynamics.MOUNTED_SMART_TANK.get(),new SmartTankInventory(()->capacity,()->types,()->{}));
        this.capacity=capacity;this.types=types;this.feature=feature;wrapped.restoreMounted(fluids);
    }
    private List<FluidStack> contents(){var list=new java.util.ArrayList<FluidStack>();for(int n=0;n<wrapped.getTanks();n++){var f=wrapped.getFluidInTank(n);if(!f.isEmpty())list.add(f);}return list;}
    @Override public int fill(FluidStack fluid,FluidAction action){if(!dev.ccd.CCDFeatures.enabled(feature))return 0;int result=super.fill(fluid,action);if(action.execute()&&result>0)dirty=true;return result;}
    @Override public FluidStack drain(FluidStack fluid,FluidAction action){if(!dev.ccd.CCDFeatures.enabled(feature))return FluidStack.EMPTY;var result=super.drain(fluid,action);if(action.execute()&&!result.isEmpty())dirty=true;return result;}
    @Override public FluidStack drain(int amount,FluidAction action){if(!dev.ccd.CCDFeatures.enabled(feature))return FluidStack.EMPTY;var result=super.drain(amount,action);if(action.execute()&&!result.isEmpty())dirty=true;return result;}
    @Override public boolean isDirty(){return dirty;}
    @Override public void markClean(){dirty=false;}
    @Override public void afterSync(com.simibubi.create.content.contraptions.Contraption contraption,BlockPos pos){if(contraption.getBlockEntityClientSide(pos) instanceof SmartFluidTankBlockEntity tank)tank.restoreMountedContents(contents());}
    @Override public void unmount(Level level,BlockState state,BlockPos pos,BlockEntity entity){if(entity instanceof SmartFluidTankBlockEntity tank)tank.restoreMountedContents(contents());}
    public static final class Type extends MountedFluidStorageType<SmartTankMountedStorage>{
        public Type(){super(SmartTankMountedStorage.CODEC);}
        @Override public SmartTankMountedStorage mount(Level level,BlockState state,BlockPos pos,BlockEntity entity){
            if(!(entity instanceof SmartFluidTankBlockEntity tank)||!tank.isController())return null;
            var view=tank.inventory.snapshot();
            return view==null?null:new SmartTankMountedStorage((int)Math.min(Integer.MAX_VALUE,view.capacity()),dev.ccd.CCDConfig.SMART_TANK_MAX_FLUIDS.get(),view.fluids(),
                net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath());
        }
    }
}
